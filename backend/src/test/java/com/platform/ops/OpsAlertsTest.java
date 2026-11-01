package com.platform.ops;

import com.platform.analytics.AnalyticsEventRepository;
import com.platform.analytics.AnalyticsEventType;
import com.platform.common.config.AppProperties;
import com.platform.reports.HostelryReportRepository;
import com.platform.reports.HostelryReportStatus;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OpsAlertsTest {

    private static final Instant NOW = Instant.parse("2026-11-01T07:00:00Z");

    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private final AppProperties props = new AppProperties();
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    @TempDir
    Path backups;

    private double freeDisk = 0.6;

    @BeforeEach
    void setUp() {
        props.getOps().setAlertEmail("yo@hostely.test");
        props.getOps().setBackupsDir(backups.toString());
        JavaMailSenderImpl real = new JavaMailSenderImpl();
        when(mailSender.createMimeMessage()).thenAnswer(invocation -> real.createMimeMessage());
    }

    @Test
    void errorsAlertOncePerCooldownAndFeedTheDigest() {
        OpsAlertService alerts = new OpsAlertService(mailSender, props, clock);
        alerts.reportError("GET /api/v1/x", new IllegalStateException("boom"));
        alerts.reportError("GET /api/v1/x", new IllegalStateException("boom otra vez"));

        verify(mailSender, timeout(2000).times(1)).send(any(MimeMessage.class));
        OpsAlertService.ErrorDigest digest = alerts.drainDigest();
        assertThat(digest.count()).isEqualTo(2);
        assertThat(digest.recent().get(0)).contains("boom otra vez");
        assertThat(alerts.drainDigest().count()).isZero();
    }

    @Test
    void noAlertEmailMeansNoMail() {
        props.getOps().setAlertEmail("");
        OpsAlertService alerts = new OpsAlertService(mailSender, props, clock);
        assertThat(alerts.send("x", "y")).isFalse();
        verify(mailSender, times(0)).send(any(MimeMessage.class));
    }

    @Test
    void quietDayIsAllClear() throws Exception {
        backup("db-20261101.dump", Duration.ofHours(5));
        backup(".offsite-ok", Duration.ofHours(4));
        DailyOpsReport.Report report = report(0, 0);

        assertThat(report.warnings()).isEmpty();
        assertThat(report.subject()).contains("01/11").contains("todo en orden").contains("3 altas");
        assertThat(report.body()).startsWith("Todo en orden")
                .contains("Última copia: db-20261101.dump, hace 5 h")
                .contains("Copia externa: hace 4 h");
    }

    @Test
    void staleBackupOpenReportsAndErrorsAreFlagged() throws Exception {
        backup("db-20261029.dump", Duration.ofHours(60));
        backup(".offsite-ok", Duration.ofHours(10));
        DailyOpsReport.Report report = report(2, 1);

        assertThat(report.warnings()).hasSize(3);
        assertThat(report.subject()).contains("3 cosa(s) que revisar");
        assertThat(report.body())
                .contains("2 reporte(s) de negocio sin revisar")
                .contains("1 error(es) del servidor")
                .contains("tiene 60 h");
    }

    @Test
    void lowDiskIsFlagged() throws Exception {
        backup("db-20261101.dump", Duration.ofHours(5));
        backup(".offsite-ok", Duration.ofHours(4));
        freeDisk = 0.05;
        assertThat(report(0, 0).warnings()).containsExactly("Queda poco disco: 5 % libre.");
    }

    @Test
    void backupsOnlyOnTheServerAreFlagged() throws Exception {
        backup("db-20261101.dump", Duration.ofHours(5));
        assertThat(report(0, 0).warnings()).containsExactly(
                "Las copias no se están guardando fuera del servidor (configura OFFSITE_REMOTE).");
    }

    @Test
    void emptyBackupIsFlagged() throws Exception {
        File empty = Files.writeString(backups.resolve("db-20261101.dump"), "").toFile();
        assertThat(empty.setLastModified(NOW.minus(Duration.ofHours(5)).toEpochMilli())).isTrue();
        backup(".offsite-ok", Duration.ofHours(4));
        assertThat(report(0, 0).warnings()).containsExactly(
                "La última copia (db-20261101.dump) está vacía: no serviría para restaurar.");
    }

    @Test
    void missingBackupsAreFlagged() {
        assertThat(report(0, 0).warnings()).anyMatch(item -> item.startsWith("No hay ninguna copia"));
    }

    private DailyOpsReport.Report report(long openReports, int errors) {
        AnalyticsEventRepository events = mock(AnalyticsEventRepository.class);
        when(events.countByEventTypeAndCreatedAtAfter(any(), any())).thenReturn(0L);
        when(events.countByEventTypeAndCreatedAtAfter(AnalyticsEventType.USER_REGISTERED, NOW.minus(Duration.ofDays(1))))
                .thenReturn(3L);
        HostelryReportRepository reports = mock(HostelryReportRepository.class);
        when(reports.countByStatus(HostelryReportStatus.OPEN)).thenReturn(openReports);
        props.getOps().setAlertEmail("");
        OpsAlertService alerts = new OpsAlertService(mailSender, props, clock);
        for (int i = 0; i < errors; i++) {
            alerts.reportError("POST /api/v1/y", new RuntimeException("fallo"));
        }
        return new DailyOpsReport(events, reports, alerts, props, clock, folder -> freeDisk).build();
    }

    private void backup(String name, Duration age) throws Exception {
        File file = Files.writeString(backups.resolve(name), "dump").toFile();
        assertThat(file.setLastModified(NOW.minus(age).toEpochMilli())).isTrue();
    }
}
