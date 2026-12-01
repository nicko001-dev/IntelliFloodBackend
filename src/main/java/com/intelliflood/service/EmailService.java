package com.intelliflood.service;

import com.intelliflood.config.IntelliFloodProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    public record EmailResult(boolean ok, boolean simulated, String error) {}

    private final IntelliFloodProperties props;
    private final JavaMailSender mailSender;

    public EmailService(IntelliFloodProperties props, @Autowired(required = false) JavaMailSender mailSender) {
        this.props = props;
        this.mailSender = mailSender;
    }

    public EmailResult send(String to, String subject, String body) {
        if (mailSender == null) {
            log.info("[EMAIL SIMULÉ] -> {} | {} : {}", to, subject, body);
            return new EmailResult(true, true, null);
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(props.getOnpc().getSmtpFrom());
            msg.setTo(to);
            msg.setSubject(subject);
            msg.setText(body);
            mailSender.send(msg);
            return new EmailResult(true, false, null);
        } catch (Exception ex) {
            log.warn("Erreur envoi email -> {} : {}", to, ex.getMessage());
            return new EmailResult(false, false, ex.getMessage());
        }
    }
}
