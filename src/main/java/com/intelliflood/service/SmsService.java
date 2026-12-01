package com.intelliflood.service;

import com.intelliflood.config.IntelliFloodProperties;
import com.intelliflood.transformer.SubscriptionTransformer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Service
public class SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsService.class);

    public record SendResult(boolean ok, boolean simulated, String error, String provider) {}

    private final IntelliFloodProperties props;

    public SmsService(IntelliFloodProperties props) {
        this.props = props;
    }

    public String getProviderName() {
        String p = props.getSms().getProvider();
        return (p == null || p.isBlank()) ? "console" : p.toLowerCase();
    }

    public SendResult send(String to, String text) {
        String provider = getProviderName();
        try {
            if ("twilio".equals(provider)) {
                return sendTwilio(to, text);
            }
            if ("africastalking".equals(provider)) {
                return sendAfricasTalking(to, text);
            }
            log.info("[SMS SIMULÉ] -> {} : {}", SubscriptionTransformer.maskPhone(to), text);
            return new SendResult(true, true, null, "console");
        } catch (Exception ex) {
            log.warn("Erreur envoi SMS ({}) : {}", provider, ex.getMessage());
            String msg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            return new SendResult(false, false, msg.substring(0, Math.min(200, msg.length())), provider);
        }
    }

    private SendResult sendTwilio(String to, String text) {
        var sms = props.getSms();
        String auth = Base64.getEncoder().encodeToString((sms.getTwilioAccountSid() + ":" + sms.getTwilioAuthToken()).getBytes(StandardCharsets.UTF_8));
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("To", to);
        form.add("From", sms.getTwilioFrom());
        form.add("Body", text);

        RestClient.create().post()
                .uri("https://api.twilio.com/2010-04-01/Accounts/" + sms.getTwilioAccountSid() + "/Messages.json")
                .header("Authorization", "Basic " + auth)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .toBodilessEntity();
        return new SendResult(true, false, null, "twilio");
    }

    private SendResult sendAfricasTalking(String to, String text) {
        var sms = props.getSms();
        String host = sms.isAtSandbox() ? "api.sandbox.africastalking.com" : "api.africastalking.com";
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("username", sms.getAtUsername());
        form.add("to", to);
        form.add("message", text);
        if (sms.getAtSenderId() != null && !sms.getAtSenderId().isBlank()) {
            form.add("from", sms.getAtSenderId());
        }
        RestClient.create().post()
                .uri("https://" + host + "/version1/messaging")
                .header("apiKey", sms.getAtApiKey())
                .header("Accept", "application/json")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .toBodilessEntity();
        return new SendResult(true, false, null, "africastalking");
    }
}
