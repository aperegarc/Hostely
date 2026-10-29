package com.platform.auth;

import com.platform.common.config.AppProperties;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class AuthMailService {

    private static final Logger log = LoggerFactory.getLogger(AuthMailService.class);

    private final JavaMailSender mailSender;
    private final AppProperties appProperties;

    public AuthMailService(JavaMailSender mailSender, AppProperties appProperties) {
        this.mailSender = mailSender;
        this.appProperties = appProperties;
    }

    public void sendVerifyEmail(String to, String token) {
        String link = publicUrl() + "/verify?token=" + token;
        send(to, "Confirma tu correo en Hostely", """
                Hola,

                Confirma tu cuenta en Hostely abriendo este enlace (caduca en 24 horas):

                %s

                Si no te has registrado, ignora este mensaje.
                """.formatted(link));
    }

    public void sendPasswordReset(String to, String token) {
        String link = publicUrl() + "/reset?token=" + token;
        send(to, "Restablecer contraseña de Hostely", """
                Hola,

                Para elegir una contraseña nueva abre este enlace (caduca en 2 horas):

                %s

                Si no lo has pedido, ignora este mensaje.
                """.formatted(link));
    }

    private String publicUrl() {
        String url = appProperties.getSecurity().getPublicUrl();
        if (url == null || url.isBlank()) {
            return "http://localhost:5173";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private void send(String to, String subject, String body) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(appProperties.getMail().getFrom());
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body, false);
            mailSender.send(message);
        } catch (MailException | jakarta.mail.MessagingException ex) {
            log.warn("Could not send auth mail to {}: {}", to, ex.getMessage());
        }
    }
}
