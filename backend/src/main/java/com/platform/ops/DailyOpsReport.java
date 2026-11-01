package com.platform.ops;

import com.platform.analytics.AnalyticsEventRepository;
import com.platform.analytics.AnalyticsEventType;
import com.platform.common.config.AppProperties;
import com.platform.reports.HostelryReportRepository;
import com.platform.reports.HostelryReportStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.File;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.ToDoubleFunction;

/**
 * El correo de cada mañana: qué pasó ayer, qué hay que atender y si las copias y el disco están bien.
 * Es el «mantenimiento diario»: si dice «todo en orden», no hay nada que hacer.
 */
@Component
public class DailyOpsReport {

    static final Duration BACKUP_MAX_AGE = Duration.ofHours(26);
    static final double MIN_FREE_DISK = 0.15;
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    private final AnalyticsEventRepository events;
    private final HostelryReportRepository reports;
    private final OpsAlertService alerts;
    private final AppProperties appProperties;
    private final Clock clock;
    private final ToDoubleFunction<File> freeDisk;

    @Autowired
    public DailyOpsReport(
            AnalyticsEventRepository events,
            HostelryReportRepository reports,
            OpsAlertService alerts,
            AppProperties appProperties
    ) {
        this(events, reports, alerts, appProperties, Clock.systemUTC(), DailyOpsReport::freeRatio);
    }

    DailyOpsReport(
            AnalyticsEventRepository events,
            HostelryReportRepository reports,
            OpsAlertService alerts,
            AppProperties appProperties,
            Clock clock,
            ToDoubleFunction<File> freeDisk
    ) {
        this.events = events;
        this.reports = reports;
        this.alerts = alerts;
        this.appProperties = appProperties;
        this.clock = clock;
        this.freeDisk = freeDisk;
    }

    @Scheduled(cron = "${app.ops.daily-report-cron:0 0 8 * * *}", zone = "Europe/Madrid")
    public void send() {
        Report report = build();
        alerts.send(report.subject(), report.body());
    }

    Report build() {
        Instant now = Instant.now(clock);
        Instant since = now.minus(Duration.ofDays(1));
        List<String> warnings = new ArrayList<>();

        long openReports = reports.countByStatus(HostelryReportStatus.OPEN);
        if (openReports > 0) {
            warnings.add(openReports + " reporte(s) de negocio sin revisar: " + url("/app/admin/reports"));
        }
        OpsAlertService.ErrorDigest errors = alerts.drainDigest();
        if (errors.count() > 0) {
            warnings.add(errors.count() + " error(es) del servidor en las últimas 24 h.");
        }
        String backups = backupStatus(now, warnings);

        long signups = count(AnalyticsEventType.USER_REGISTERED, since);
        long unlocks = count(AnalyticsEventType.LEAD_UNLOCKED, since);
        StringBuilder body = new StringBuilder();
        body.append(warnings.isEmpty() ? "Todo en orden. No hace falta que hagas nada.\n" : "Revisa esto:\n");
        warnings.forEach(item -> body.append("  • ").append(item).append('\n'));
        body.append("\nÚltimas 24 h\n");
        line(body, "Altas", signups);
        line(body, "Necesidades publicadas", count(AnalyticsEventType.NEED_CREATED, since));
        line(body, "Peticiones de contacto", count(AnalyticsEventType.INTEREST_CREATED, since));
        line(body, "Contactos aceptados", unlocks);
        line(body, "Packs comprados", count(AnalyticsEventType.CREDITS_PURCHASED, since));
        line(body, "Clientes ganados", count(AnalyticsEventType.DEAL_WON, since));
        line(body, "Topes de proveedores alcanzados", count(AnalyticsEventType.INTEREST_LIMIT_REACHED, since));
        line(body, "Cuentas borradas", count(AnalyticsEventType.ACCOUNT_DELETED, since));
        body.append("\nSistema\n  ").append(backups).append('\n');
        if (!errors.recent().isEmpty()) {
            body.append("\nÚltimos errores\n");
            errors.recent().forEach(item -> body.append("  ").append(item).append('\n'));
        }
        body.append("\nEmbudo completo: ").append(url("/app/admin/funnel")).append('\n');

        String day = DateTimeFormatter.ofPattern("dd/MM").format(now.atZone(MADRID));
        String subject = "[Hostely] " + day + " · "
                + (warnings.isEmpty() ? "todo en orden" : warnings.size() + " cosa(s) que revisar")
                + " · " + signups + " altas, " + unlocks + " contactos";
        return new Report(subject, body.toString(), warnings);
    }

    private String backupStatus(Instant now, List<String> warnings) {
        String dir = appProperties.getOps().getBackupsDir();
        if (dir == null || dir.isBlank()) {
            return "Copias: sin comprobar (OPS_BACKUPS_DIR vacío).";
        }
        File folder = new File(dir);
        File[] files = folder.listFiles(file -> file.isFile() && !file.getName().startsWith("."));
        Optional<File> latest = files == null
                ? Optional.empty()
                : Arrays.stream(files).max(Comparator.comparingLong(File::lastModified));
        String status;
        if (latest.isEmpty()) {
            warnings.add("No hay ninguna copia de seguridad en " + dir + ".");
            status = "Copias: ninguna.";
        } else {
            Duration age = Duration.between(Instant.ofEpochMilli(latest.get().lastModified()), now);
            if (age.compareTo(BACKUP_MAX_AGE) > 0) {
                warnings.add("La última copia de seguridad tiene " + age.toHours() + " h: el servicio backup no está funcionando.");
            }
            if (latest.get().length() == 0) {
                warnings.add("La última copia (" + latest.get().getName() + ") está vacía: no serviría para restaurar.");
            }
            status = "Última copia: " + latest.get().getName() + ", hace " + age.toHours() + " h.";
        }
        File offsite = new File(folder, ".offsite-ok");
        if (!offsite.isFile()) {
            warnings.add("Las copias no se están guardando fuera del servidor (configura OFFSITE_REMOTE).");
            status += " Copia externa: ninguna.";
        } else {
            Duration offsiteAge = Duration.between(Instant.ofEpochMilli(offsite.lastModified()), now);
            if (offsiteAge.compareTo(BACKUP_MAX_AGE.plusHours(2)) > 0) {
                warnings.add("La copia externa lleva " + offsiteAge.toHours() + " h sin actualizarse: revisa el servicio offsite.");
            }
            status += " Copia externa: hace " + offsiteAge.toHours() + " h.";
        }
        double free = freeDisk.applyAsDouble(folder);
        if (free >= 0) {
            if (free < MIN_FREE_DISK) {
                warnings.add("Queda poco disco: " + Math.round(free * 100) + " % libre.");
            }
            status += " Disco libre: " + Math.round(free * 100) + " %.";
        }
        return status;
    }

    /** Fracción libre del disco donde están las copias (el del servidor), o -1 si no se puede saber. */
    private static double freeRatio(File folder) {
        long total = folder.getTotalSpace();
        return total > 0 ? (double) folder.getUsableSpace() / total : -1;
    }

    private long count(AnalyticsEventType type, Instant since) {
        return events.countByEventTypeAndCreatedAtAfter(type, since);
    }

    private static void line(StringBuilder body, String label, long value) {
        body.append("  ").append(label).append(": ").append(value).append('\n');
    }

    private String url(String path) {
        return appProperties.getSecurity().getPublicUrl() + path;
    }

    record Report(String subject, String body, List<String> warnings) {
    }
}
