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

    public static class Jwt {
        private String secret;
        private long expirationMs = 86_400_000L;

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

        public int getUnlockCost() {
            return unlockCost;
        }

        public void setUnlockCost(int unlockCost) {
            this.unlockCost = unlockCost;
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
        private boolean openApiEnabled = true;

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
    }
}
