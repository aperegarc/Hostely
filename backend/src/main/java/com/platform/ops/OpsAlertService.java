package com.platform.ops;

import com.platform.common.config.AppProperties;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Avisa al dueño de la plataforma de los errores graves (un 500, un job que falla) por correo,
 * como mucho uno cada {@code app.ops.error-cooldown-minutes}, y lleva la cuenta para el resumen diario.
 */
@Service
public class OpsAlertService {

    private static final Logger log = LoggerFactory.getLogger(OpsAlertService.class);
    private static final int RECENT = 5;

    private final JavaMailSender mailSender;
    private final AppProperties appProperties;
    private final Clock clock;
    private final AtomicInteger errorsSinceReport = new AtomicInteger();
    private final Deque<String> recent = new ArrayDeque<>();
    private Instant lastAlertAt = Instant.EPOCH;
    private int suppressed;

    @Autowired
    public OpsAlertService(JavaMailSender mailSender, AppProperties appProperties) {
        this(mailSender, appProperties, Clock.systemUTC());
    }

    OpsAlertService(JavaMailSender mailSender, AppProperties appProperties, Clock clock) {
        this.mailSender = mailSender;
        this.appProperties = appProperties;
        this.clock = clock;
    }

    public void reportError(String where, Throwable error) {
        errorsSinceReport.incrementAndGet();
        String line = Instant.now(clock) + " · " + where + " · " + summary(error);
        String body;
        synchronized (this) {
            recent.addFirst(line);
            while (recent.size() > RECENT) {
                recent.removeLast();
            }
            Duration cooldown = Duration.ofMinutes(appProperties.getOps().getErrorCooldownMinutes());
            if (Instant.now(clock).isBefore(lastAlertAt.plus(cooldown))) {
                suppressed++;
                return;
            }
            lastAlertAt = Instant.now(clock);
            body = """
                    Ha fallado algo en Hostely.

                    %s
                    %s
                    Detalle completo en el log del servidor:
                      docker compose -f docker-compose.prod.yml logs --since 1h api
                    """.formatted(line, suppressed > 0
                    ? "\n(" + suppressed + " errores más desde el último aviso.)\n"
                    : "");
            suppressed = 0;
        }
        String subject = "[Hostely] Error: " + where;
        CompletableFuture.runAsync(() -> send(subject, body));
    }

    /** Errores desde el último resumen diario, y los últimos mensajes; reinicia la cuenta. */
    public synchronized ErrorDigest drainDigest() {
        return new ErrorDigest(errorsSinceReport.getAndSet(0), List.copyOf(recent));
    }

    boolean send(String subject, String body) {
        String to = appProperties.getOps().getAlertEmail();
        if (to == null || to.isBlank()) {
            return false;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(appProperties.getMail().getFrom());
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body);
            mailSender.send(message);
            return true;
        } catch (Exception ex) {
            // Si el correo también falla, al menos queda en el log.
            log.warn("No se pudo enviar la alerta '{}': {}", subject, ex.getMessage());
            return false;
        }
    }

    private static String summary(Throwable error) {
        Throwable root = error;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String message = root.getMessage() == null ? "" : ": " + root.getMessage();
        String text = root.getClass().getSimpleName() + message;
        return text.length() > 300 ? text.substring(0, 300) + "…" : text;
    }

    public record ErrorDigest(int count, List<String> recent) {
    }
}
