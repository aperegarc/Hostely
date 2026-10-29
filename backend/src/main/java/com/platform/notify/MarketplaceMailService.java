package com.platform.notify;

import com.platform.common.config.AppProperties;
import com.platform.distributors.Distributor;
import com.platform.hostelries.Hostelry;
import com.platform.matching.Match;
import com.platform.needs.Need;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.util.stream.Collectors;

@Service
public class MarketplaceMailService {

    private static final Logger log = LoggerFactory.getLogger(MarketplaceMailService.class);

    private final JavaMailSender mailSender;
    private final AppProperties appProperties;

    public MarketplaceMailService(JavaMailSender mailSender, AppProperties appProperties) {
        this.mailSender = mailSender;
        this.appProperties = appProperties;
    }

    public void notifyDistributorOfInterest(Match match) {
        Distributor distributor = match.getDistributor();
        String to = distributor.getUser().getEmail();
        String categories = categories(match);
        String link = publicUrl() + "/app/opportunities/" + match.getId();
        send(to, "Un hostelero de " + match.getHostelry().getCity() + " quiere contacto", """
                Hola,

                Un negocio de %s ha marcado interés en lo que repartes (%s).
                Todavía no ves teléfono ni email: gasta 1 crédito solo si quieres esa ficha.

                Abrir la oportunidad:
                %s
                """.formatted(match.getHostelry().getCity(), categories, link));
    }

    public void notifyHosteleroOfUnlock(Match match) {
        Hostelry hostelry = match.getHostelry();
        String to = hostelry.getEmail() == null || hostelry.getEmail().isBlank()
                ? hostelry.getUser().getEmail()
                : hostelry.getEmail();
        String company = match.getDistributor().getCompanyName();
        String link = publicUrl() + "/app/matches/" + match.getId();
        send(to, company + " ha aceptado el contacto", """
                Hola,

                %s ha aceptado tu solicitud en Hostely. Ya puedes ver teléfono y email en la ficha.

                %s
                """.formatted(company, link));
    }

    public void remindDistributorOfInterest(Match match) {
        Distributor distributor = match.getDistributor();
        String to = distributor.getUser().getEmail();
        String link = publicUrl() + "/app/opportunities/" + match.getId();
        send(to, "Sigue abierto el interés de un hostelero en " + match.getHostelry().getCity(), """
                Hola,

                Hace una semana un negocio de %s marcó interés (%s) y todavía no has aceptado el contacto.
                Si no te encaja, puedes ignorar este correo. Si sí, 1 crédito abre esa ficha.

                %s
                """.formatted(match.getHostelry().getCity(), categories(match), link));
    }

    public void inviteDistributor(String to, String tradeName, String city) {
        String link = publicUrl() + "/register?role=DISTRIBUTOR";
        send(to, tradeName + " te invita a Hostely", """
                Hola,

                %s (%s) te invita a Hostely, el marketplace B2B de hostelería en Galicia.
                El hostelero publica lo que necesita. Tú solo pagas un crédito si hay interés real y quieres el contacto.

                Crear cuenta de distribuidor:
                %s
                """.formatted(tradeName, city, link));
    }

    private String categories(Match match) {
        String joined = match.activeNeeds().stream()
                .map(Need::getTitle)
                .filter(title -> title != null && !title.isBlank())
                .collect(Collectors.joining(", "));
        if (!joined.isBlank()) {
            return joined;
        }
        return match.activeNeeds().stream()
                .map(need -> need.getCategory().getName())
                .distinct()
                .collect(Collectors.joining(", "));
    }

    private String publicUrl() {
        String url = appProperties.getSecurity().getPublicUrl();
        if (url == null || url.isBlank()) {
            return "http://localhost:5173";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private void send(String to, String subject, String body) {
        if (to == null || to.isBlank()) {
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(appProperties.getMail().getFrom());
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body, false);
            mailSender.send(message);
        } catch (MailException | jakarta.mail.MessagingException ex) {
            log.warn("Could not send marketplace mail to {}: {}", to, ex.getMessage());
        }
    }
}
