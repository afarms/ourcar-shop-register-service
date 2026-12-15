package com.ourcar.register.account.infrastructure.security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueRequest;

@Component
@Profile("prod")
public class ResetMailer {
    private final SecretsManagerClient secrets;
    private final ObjectMapper json;
    private final String secretId;

    public ResetMailer(SecretsManagerClient secrets, ObjectMapper json,
                       @Value("${register.auth.smtp-secret-id}") String secretId) {
        this.secrets = secrets;
        this.json = json;
        this.secretId = secretId;
    }

    public void send(String recipient, String code, long minutes) {
        var smtp = sender();
        var message = new SimpleMailMessage();
        message.setFrom(smtp.getUsername());
        message.setTo(recipient);
        message.setSubject("Redefina sua senha OurCar");
        message.setText("Código OurCar válido por " + minutes + " minutos: " + code);
        smtp.send(message);
    }

    JavaMailSenderImpl sender() {
        var response = secrets.getSecretValue(GetSecretValueRequest.builder().secretId(secretId).build());
        JsonNode config;
        try {
            config = json.readTree(response.secretString());
        } catch (JsonProcessingException invalid) {
            throw new IllegalStateException("Invalid SMTP configuration");
        }
        var smtp = new JavaMailSenderImpl();
        smtp.setDefaultEncoding("UTF-8");
        smtp.setHost(config.path("smtp_host").asText("smtp.gmail.com"));
        int port = config.hasNonNull("smtp_port") ? config.path("smtp_port").asInt(0) : 587;
        if (port < 1 || port > 65535 || smtp.getHost().isBlank()) {
            throw new IllegalStateException("Invalid SMTP endpoint");
        }
        smtp.setPort(port);
        smtp.setUsername(required(config, "smtp_user", "username", "user"));
        smtp.setPassword(required(config, "smtp_password", "password"));
        var props = smtp.getJavaMailProperties();
        props.setProperty("mail.smtp.auth", "true");
        props.setProperty("mail.smtp.starttls.enable", "true");
        props.setProperty("mail.smtp.starttls.required", "true");
        props.setProperty("mail.smtp.ssl.checkserveridentity", "true");
        props.setProperty("mail.smtp.connectiontimeout", "10000");
        props.setProperty("mail.smtp.timeout", "10000");
        props.setProperty("mail.smtp.writetimeout", "10000");
        return smtp;
    }

    private static String required(JsonNode config, String... names) {
        for (String name : names) {
            String value = config.path(name).textValue();
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        throw new IllegalStateException("Missing SMTP credential");
    }
}
