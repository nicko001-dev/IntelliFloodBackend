package com.intelliflood.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Arrays;
import java.util.List;

@ConfigurationProperties(prefix = "intelliflood")
public class IntelliFloodProperties {

    public static final String DEFAULT_ADMIN_KEY = "change-me-admin-key";

    private String environment = "development";
    private String corsOrigins = "*";
    private boolean trustProxy = false;
    private String defaultPhoneRegion = "CI";
    private boolean seed = false;

    private String adminApiKey = DEFAULT_ADMIN_KEY;
    private String sensorApiKey = "";

    private int riseWindowMinutes = 5;
    private int sensorOfflineAfterSeconds = 300;
    private int alertCooldownSeconds = 300;
    private boolean smsOnOrange = false;
    private boolean onpcNotifyOnOrange = false;

    private Ai ai = new Ai();
    private Sms sms = new Sms();
    private Onpc onpc = new Onpc();
    private Push push = new Push();
    private Mqtt mqtt = new Mqtt();
    private RateLimit rateLimit = new RateLimit();

    public static List<String> splitCsv(String value) {
        if (value == null || value.isBlank()) return List.of();
        return Arrays.stream(value.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public List<String> getCorsOriginsList() {
        List<String> list = splitCsv(corsOrigins);
        return list.isEmpty() ? List.of("*") : list;
    }

    public List<String> getOnpcPhones() { return splitCsv(onpc.getPhoneNumbers()); }
    public List<String> getOnpcEmailList() { return splitCsv(onpc.getEmails()); }

    public String getEnvironment() { return environment; }
    public void setEnvironment(String environment) { this.environment = environment; }
    public String getCorsOrigins() { return corsOrigins; }
    public void setCorsOrigins(String corsOrigins) { this.corsOrigins = corsOrigins; }
    public boolean isTrustProxy() { return trustProxy; }
    public void setTrustProxy(boolean trustProxy) { this.trustProxy = trustProxy; }
    public String getDefaultPhoneRegion() { return defaultPhoneRegion; }
    public void setDefaultPhoneRegion(String defaultPhoneRegion) { this.defaultPhoneRegion = defaultPhoneRegion; }
    public boolean isSeed() { return seed; }
    public void setSeed(boolean seed) { this.seed = seed; }
    public String getAdminApiKey() { return adminApiKey; }
    public void setAdminApiKey(String adminApiKey) { this.adminApiKey = adminApiKey; }
    public String getSensorApiKey() { return sensorApiKey; }
    public void setSensorApiKey(String sensorApiKey) { this.sensorApiKey = sensorApiKey; }
    public int getRiseWindowMinutes() { return riseWindowMinutes; }
    public void setRiseWindowMinutes(int riseWindowMinutes) { this.riseWindowMinutes = riseWindowMinutes; }
    public int getSensorOfflineAfterSeconds() { return sensorOfflineAfterSeconds; }
    public void setSensorOfflineAfterSeconds(int s) { this.sensorOfflineAfterSeconds = s; }
    public int getAlertCooldownSeconds() { return alertCooldownSeconds; }
    public void setAlertCooldownSeconds(int alertCooldownSeconds) { this.alertCooldownSeconds = alertCooldownSeconds; }
    public boolean isSmsOnOrange() { return smsOnOrange; }
    public void setSmsOnOrange(boolean smsOnOrange) { this.smsOnOrange = smsOnOrange; }
    public boolean isOnpcNotifyOnOrange() { return onpcNotifyOnOrange; }
    public void setOnpcNotifyOnOrange(boolean onpcNotifyOnOrange) { this.onpcNotifyOnOrange = onpcNotifyOnOrange; }
    public Ai getAi() { return ai; }
    public void setAi(Ai ai) { this.ai = ai; }
    public Sms getSms() { return sms; }
    public void setSms(Sms sms) { this.sms = sms; }
    public Onpc getOnpc() { return onpc; }
    public void setOnpc(Onpc onpc) { this.onpc = onpc; }
    public Push getPush() { return push; }
    public void setPush(Push push) { this.push = push; }
    public Mqtt getMqtt() { return mqtt; }
    public void setMqtt(Mqtt mqtt) { this.mqtt = mqtt; }
    public RateLimit getRateLimit() { return rateLimit; }
    public void setRateLimit(RateLimit rateLimit) { this.rateLimit = rateLimit; }

    public static class Ai {
        private String provider = "none";
        private String apiKey = "";
        private String model = "gemini-2.5-flash-lite";
        private String baseUrl = "http://localhost:11434/v1";
        private String geminiBaseUrl = "https://generativelanguage.googleapis.com/v1beta";
        private double timeoutSeconds = 8.0;

        public String getProvider() { return provider; }
        public void setProvider(String provider) { this.provider = provider; }
        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }
        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public String getGeminiBaseUrl() { return geminiBaseUrl; }
        public void setGeminiBaseUrl(String geminiBaseUrl) { this.geminiBaseUrl = geminiBaseUrl; }
        public double getTimeoutSeconds() { return timeoutSeconds; }
        public void setTimeoutSeconds(double timeoutSeconds) { this.timeoutSeconds = timeoutSeconds; }
    }

    public static class Sms {
        private String provider = "console";
        private String twilioAccountSid = "";
        private String twilioAuthToken = "";
        private String twilioFrom = "";
        private String atUsername = "";
        private String atApiKey = "";
        private String atSenderId = "";
        private boolean atSandbox = true;

        public String getProvider() { return provider; }
        public void setProvider(String provider) { this.provider = provider; }
        public String getTwilioAccountSid() { return twilioAccountSid; }
        public void setTwilioAccountSid(String s) { this.twilioAccountSid = s; }
        public String getTwilioAuthToken() { return twilioAuthToken; }
        public void setTwilioAuthToken(String s) { this.twilioAuthToken = s; }
        public String getTwilioFrom() { return twilioFrom; }
        public void setTwilioFrom(String s) { this.twilioFrom = s; }
        public String getAtUsername() { return atUsername; }
        public void setAtUsername(String s) { this.atUsername = s; }
        public String getAtApiKey() { return atApiKey; }
        public void setAtApiKey(String s) { this.atApiKey = s; }
        public String getAtSenderId() { return atSenderId; }
        public void setAtSenderId(String s) { this.atSenderId = s; }
        public boolean isAtSandbox() { return atSandbox; }
        public void setAtSandbox(boolean atSandbox) { this.atSandbox = atSandbox; }
    }

    public static class Onpc {
        private String phoneNumbers = "";
        private String emails = "";
        private String smtpFrom = "alertes@intelliflood.local";

        public String getPhoneNumbers() { return phoneNumbers; }
        public void setPhoneNumbers(String phoneNumbers) { this.phoneNumbers = phoneNumbers; }
        public String getEmails() { return emails; }
        public void setEmails(String emails) { this.emails = emails; }
        public String getSmtpFrom() { return smtpFrom; }
        public void setSmtpFrom(String smtpFrom) { this.smtpFrom = smtpFrom; }
    }

    public static class Push {
        private String provider = "none";
        private String fcmProjectId = "";
        private String fcmServiceAccountFile = "";

        public String getProvider() { return provider; }
        public void setProvider(String provider) { this.provider = provider; }
        public String getFcmProjectId() { return fcmProjectId; }
        public void setFcmProjectId(String s) { this.fcmProjectId = s; }
        public String getFcmServiceAccountFile() { return fcmServiceAccountFile; }
        public void setFcmServiceAccountFile(String s) { this.fcmServiceAccountFile = s; }
    }

    public static class Mqtt {
        private boolean enabled = false;
        private String host = "localhost";
        private int port = 1883;
        private String username = "";
        private String password = "";
        private String topic = "intelliflood/points/+/measurements";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getHost() { return host; }
        public void setHost(String host) { this.host = host; }
        public int getPort() { return port; }
        public void setPort(int port) { this.port = port; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getTopic() { return topic; }
        public void setTopic(String topic) { this.topic = topic; }
    }

    public static class RateLimit {
        private int globalPerMinute = 120;
        private int sensorsPerMinute = 120;

        public int getGlobalPerMinute() { return globalPerMinute; }
        public void setGlobalPerMinute(int globalPerMinute) { this.globalPerMinute = globalPerMinute; }
        public int getSensorsPerMinute() { return sensorsPerMinute; }
        public void setSensorsPerMinute(int sensorsPerMinute) { this.sensorsPerMinute = sensorsPerMinute; }
    }
}
