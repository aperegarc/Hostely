package com.platform.leads;

import com.platform.common.api.DomainException;
import com.platform.common.config.AppProperties;
import com.platform.distributors.CatalogStorageService;
import com.platform.distributors.Distributor;
import com.platform.hostelries.Hostelry;
import jakarta.mail.internet.MimeMessage;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class IntroductionMailService {

    public static final int MAX_SUBJECT = 200;
    public static final int MAX_BODY = 8000;

    private final JavaMailSender mailSender;
    private final CatalogStorageService catalogStorageService;
    private final AppProperties appProperties;

    public IntroductionMailService(
            JavaMailSender mailSender,
            CatalogStorageService catalogStorageService,
            AppProperties appProperties
    ) {
        this.mailSender = mailSender;
        this.catalogStorageService = catalogStorageService;
        this.appProperties = appProperties;
    }

    public String defaultSubject(Distributor distributor) {
        return distributor.getCompanyName() + " — contacto y catálogo";
    }

    public String defaultBody() {
        return """
                Hola {nombre},

                Tras aceptar la conexión en {plataforma}, te enviamos nuestros datos de contacto.

                Empresa: {empresa}
                Persona de contacto: {contacto}
                Teléfono: {telefono}
                Email: {email}

                {catalogo}

                Un saludo,
                {contacto}
                {empresa}
                """;
    }

    public String resolvedSubject(Distributor distributor, String override) {
        if (override != null && !override.isBlank()) {
            return trim(override.trim(), MAX_SUBJECT);
        }
        if (distributor.getIntroSubject() != null && !distributor.getIntroSubject().isBlank()) {
            return distributor.getIntroSubject();
        }
        return defaultSubject(distributor);
    }

    public String resolvedBodyTemplate(Distributor distributor, String override) {
        if (override != null && !override.isBlank()) {
            return trim(override, MAX_BODY);
        }
        if (distributor.getIntroBody() != null && !distributor.getIntroBody().isBlank()) {
            return distributor.getIntroBody();
        }
        return defaultBody();
    }

    public CatalogAttachment resolveCatalog(Distributor distributor, CatalogSource source, MultipartFile file) {
        CatalogSource effective = source == null ? CatalogSource.PROFILE : source;
        return switch (effective) {
            case NONE -> CatalogAttachment.none();
            case UPLOAD -> {
                CatalogStorageService.PdfBytes pdf = catalogStorageService.readPdf(file);
                yield new CatalogAttachment(pdf.bytes(), pdf.originalName());
            }
            case PROFILE -> profileCatalog(distributor);
        };
    }

    public void send(
            Distributor distributor,
            Hostelry hostelry,
            String subjectTemplate,
            String bodyTemplate,
            CatalogAttachment catalog
    ) {
        boolean attached = catalog != null && catalog.attached();
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(appProperties.getMail().getFrom());
            helper.setTo(hostelry.getEmail());
            helper.setReplyTo(distributor.getEmail());
            helper.setSubject(render(subjectTemplate, distributor, hostelry, attached));
            helper.setText(render(bodyTemplate, distributor, hostelry, attached), false);
            if (attached) {
                helper.addAttachment(catalog.filename(), new ByteArrayResource(catalog.bytes()));
            }
            mailSender.send(message);
        } catch (MailException | jakarta.mail.MessagingException ex) {
            throw DomainException.unprocessable(
                    "MAIL_SEND_FAILED",
                    "Could not send the introduction email. Check the mail server."
            );
        }
    }

    String render(String template, Distributor distributor, Hostelry hostelry, boolean attachedCatalog) {
        String catalogLine = attachedCatalog
                ? "Adjuntamos nuestro catálogo en PDF."
                : "Aún no hay un catálogo PDF en este envío; puedes responder a este correo si necesitas más información.";
        return template
                .replace("{nombre}", blankTo(hostelry.getContactName(), ""))
                .replace("{negocio}", blankTo(hostelry.getTradeName(), ""))
                .replace("{empresa}", blankTo(distributor.getCompanyName(), ""))
                .replace("{contacto}", blankTo(distributor.getContactName(), ""))
                .replace("{telefono}", blankTo(distributor.getPhone(), ""))
                .replace("{email}", blankTo(distributor.getEmail(), ""))
                .replace("{plataforma}", appProperties.getDisplayName())
                .replace("{catalogo}", catalogLine);
    }

    private CatalogAttachment profileCatalog(Distributor distributor) {
        if (!distributor.hasCatalogPdf()) {
            return CatalogAttachment.none();
        }
        try {
            byte[] bytes = catalogStorageService.loadBytes(distributor.getCatalogPdfStorageKey());
            String filename = distributor.getCatalogPdfOriginalName() == null
                    || distributor.getCatalogPdfOriginalName().isBlank()
                    ? "catalogo.pdf"
                    : distributor.getCatalogPdfOriginalName();
            return new CatalogAttachment(bytes, filename);
        } catch (DomainException ignored) {
            return CatalogAttachment.none();
        }
    }

    private static String blankTo(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String trim(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }

    public record CatalogAttachment(byte[] bytes, String filename) {
        static CatalogAttachment none() {
            return new CatalogAttachment(null, null);
        }

        boolean attached() {
            return bytes != null && bytes.length > 0;
        }
    }
}
