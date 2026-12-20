package com.platform.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String displayName = "Hostely";
    private final Jwt jwt = new Jwt();
    private final Credits credits = new Credits();
    private final Ads ads = new Ads();
    private final Cors cors = new Cors();
    private final Admin admin = new Admin();
    private final Uploads uploads = new Uploads();
    private final Mail mail = new Mail();
    private final Security security = new Security();
    private final Geo geo = new Geo();
    private final Stripe stripe = new Stripe();
    private final Leads leads = new Leads();
    private final Ops ops = new Ops();

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public Jwt getJwt() {
        return jwt;
    }

    public Credits getCredits() {
        return credits;
    }

    public Ads getAds() {
        return ads;
    }

    public Cors getCors() {
        return cors;
    }

    public Admin getAdmin() {
        return admin;
    }

    public Uploads getUploads() {
        return uploads;
    }

    public Mail getMail() {
        return mail;
    }

    public Security getSecurity() {
        return security;
    }

    public Geo getGeo() {
        return geo;
    }

    public Stripe getStripe() {
        return stripe;
    }

    public Ops getOps() {
        return ops;
    }

    public Leads getLeads() {
        return leads;
    }

    public static class Jwt {
        private String secret;
        private long expirationMs = 7_200_000L;

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public long getExpirationMs() {
            return expirationMs;
        }

        public void setExpirationMs(long expirationMs) {
            this.expirationMs = expirationMs;
        }
    }

    public static class Credits {
        private int unlockCost = 1;
        /**
         * Credits given once when a distributor creates its profile, so the first unlock is free.
         */
        private int welcome = 0;

        public int getUnlockCost() {
            return unlockCost;
        }

        public void setUnlockCost(int unlockCost) {
            this.unlockCost = unlockCost;
        }

        public int getWelcome() {
            return welcome;
        }

        public void setWelcome(int welcome) {
            this.welcome = welcome;
        }
    }

    /** Alertas al dueño de la plataforma: errores graves y un resumen diario. */
    public static class Ops {
        /** Destino de las alertas. Vacío = desactivadas. */
        private String alertEmail = "";
        /** Carpeta donde el contenedor de copias deja los volcados (montada en solo lectura). */
        private String backupsDir = "";
        /** Mínimo entre dos correos de error, para no inundar el buzón. */
        private int errorCooldownMinutes = 15;
        private String dailyReportCron = "0 0 8 * * *";

        public String getAlertEmail() {
            return alertEmail;
        }

        public void setAlertEmail(String alertEmail) {
            this.alertEmail = alertEmail;
        }

        public String getBackupsDir() {
            return backupsDir;
        }

        public void setBackupsDir(String backupsDir) {
            this.backupsDir = backupsDir;
        }

        public int getErrorCooldownMinutes() {
            return errorCooldownMinutes;
        }

        public void setErrorCooldownMinutes(int errorCooldownMinutes) {
            this.errorCooldownMinutes = errorCooldownMinutes;
        }

        public String getDailyReportCron() {
            return dailyReportCron;
        }

        public void setDailyReportCron(String dailyReportCron) {
            this.dailyReportCron = dailyReportCron;
        }
    }

    public static class Leads {
        /**
         * How many distributors a hostelero can be connected with (interest or accepted) while
         * their needs are active. Keeps each paid lead shared with few competitors.
         */
        private int maxConnectionsPerHostelry = 5;

        /**
         * How many distributors a hostelero can ask for contact on the same need. Without it a
         * hostelero could tap every supplier and they would all pay for the same client.
         */
        private int maxConnectionsPerNeed = 3;

        public int getMaxConnectionsPerNeed() {
            return maxConnectionsPerNeed;
        }

        public void setMaxConnectionsPerNeed(int maxConnectionsPerNeed) {
            this.maxConnectionsPerNeed = maxConnectionsPerNeed;
        }

        public int getMaxConnectionsPerHostelry() {
            return maxConnectionsPerHostelry;
        }

        public void setMaxConnectionsPerHostelry(int maxConnectionsPerHostelry) {
            this.maxConnectionsPerHostelry = maxConnectionsPerHostelry;
        }
    }

    public static class Ads {
        private int creditCost = 10;
        private int durationDays = 7;

        public int getCreditCost() {
            return creditCost;
        }

        public void setCreditCost(int creditCost) {
            this.creditCost = creditCost;
        }

        public int getDurationDays() {
            return durationDays;
        }

        public void setDurationDays(int durationDays) {
            this.durationDays = durationDays;
        }
    }

    public static class Cors {
        private String allowedOrigins = "http://localhost:5173";

        public String getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(String allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }

    public static class Admin {
        private String bootstrapEmail = "";
        private String bootstrapPassword = "";

        public String getBootstrapEmail() {
            return bootstrapEmail;
        }

        public void setBootstrapEmail(String bootstrapEmail) {
            this.bootstrapEmail = bootstrapEmail;
        }

        public String getBootstrapPassword() {
            return bootstrapPassword;
        }

        public void setBootstrapPassword(String bootstrapPassword) {
            this.bootstrapPassword = bootstrapPassword;
        }
    }

    public static class Uploads {
        private String dir = "uploads";

        public String getDir() {
            return dir;
        }

        public void setDir(String dir) {
            this.dir = dir;
        }
    }

    public static class Mail {
        private String from = "Hostely <noreply@hostely.local>";
        private boolean localCapture = true;
        /** false mientras no haya proveedor de correo: la web no promete correos que no llegarían. */
        private boolean enabled = true;
        private String inboxUrl = "http://localhost:8025";

        public String getFrom() {
            return from;
        }

        public void setFrom(String from) {
            this.from = from;
        }

        public boolean isLocalCapture() {
            return localCapture;
        }

        public void setLocalCapture(boolean localCapture) {
            this.localCapture = localCapture;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getInboxUrl() {
            return inboxUrl;
        }

        public void setInboxUrl(String inboxUrl) {
            this.inboxUrl = inboxUrl;
        }
    }

    public static class Security {
        /**
         * Local/dev only. Production must set this false and use a random JWT_SECRET.
         */
        private boolean allowInsecureDefaults = true;
        private boolean rateLimitEnabled = true;
        private boolean trustForwardedFor = false;
        /** Cabecera con la IP del visitante cuando el último salto es un proxy común a todos (Vercel). */
        private String clientIpHeader = "";
        private boolean openApiEnabled = true;
        private boolean emailVerificationRequired = true;
        /** false cierra las altas: nadie puede crear cuentas ni dejar datos reales. */
        private boolean registrationEnabled = true;
        private boolean cookieSecure = false;
        private String cookieName = "hostely_session";
        private String publicUrl = "http://localhost:5173";

        public boolean isAllowInsecureDefaults() {
            return allowInsecureDefaults;
        }

        public void setAllowInsecureDefaults(boolean allowInsecureDefaults) {
            this.allowInsecureDefaults = allowInsecureDefaults;
        }

        public boolean isRateLimitEnabled() {
            return rateLimitEnabled;
        }

        public void setRateLimitEnabled(boolean rateLimitEnabled) {
            this.rateLimitEnabled = rateLimitEnabled;
        }

        public String getClientIpHeader() {
            return clientIpHeader;
        }

        public void setClientIpHeader(String clientIpHeader) {
            this.clientIpHeader = clientIpHeader;
        }

        public boolean isTrustForwardedFor() {
            return trustForwardedFor;
        }

        public void setTrustForwardedFor(boolean trustForwardedFor) {
            this.trustForwardedFor = trustForwardedFor;
        }

        public boolean isOpenApiEnabled() {
            return openApiEnabled;
        }

        public void setOpenApiEnabled(boolean openApiEnabled) {
            this.openApiEnabled = openApiEnabled;
        }

        public boolean isEmailVerificationRequired() {
            return emailVerificationRequired;
        }

        public boolean isRegistrationEnabled() {
            return registrationEnabled;
        }

        public void setRegistrationEnabled(boolean registrationEnabled) {
            this.registrationEnabled = registrationEnabled;
        }

        public void setEmailVerificationRequired(boolean emailVerificationRequired) {
            this.emailVerificationRequired = emailVerificationRequired;
        }

        public boolean isCookieSecure() {
            return cookieSecure;
        }

        public void setCookieSecure(boolean cookieSecure) {
            this.cookieSecure = cookieSecure;
        }

        public String getCookieName() {
            return cookieName;
        }

        public void setCookieName(String cookieName) {
            this.cookieName = cookieName;
        }

        public String getPublicUrl() {
            return publicUrl;
        }

        public void setPublicUrl(String publicUrl) {
            this.publicUrl = publicUrl;
        }
    }

    public static class Geo {
        /**
         * When true, hostelry pins and coverage polygons must sit inside Galicia.
         * Tests turn this off because fixtures use Madrid.
         */
        private boolean restrictToLaunchRegion = true;

        public boolean isRestrictToLaunchRegion() {
            return restrictToLaunchRegion;
        }

        public void setRestrictToLaunchRegion(boolean restrictToLaunchRegion) {
            this.restrictToLaunchRegion = restrictToLaunchRegion;
        }
    }

    public static class Stripe {
        private String secretKey = "";
        private String webhookSecret = "";
        /** Stripe Tax Rate (e.g. IVA 21 % exclusive) added to every credit pack; blank charges the bare price. */
        private String taxRateId = "";

        public String getTaxRateId() {
            return taxRateId;
        }

        public void setTaxRateId(String taxRateId) {
            this.taxRateId = taxRateId;
        }

        public String getSecretKey() {
            return secretKey;
        }

        public void setSecretKey(String secretKey) {
            this.secretKey = secretKey;
        }

        public String getWebhookSecret() {
            return webhookSecret;
        }

        public void setWebhookSecret(String webhookSecret) {
            this.webhookSecret = webhookSecret;
        }

        public boolean isConfigured() {
            return secretKey != null && !secretKey.isBlank();
        }
    }
}
