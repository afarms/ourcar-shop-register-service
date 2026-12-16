package com.ourcar.register.account.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueRequest;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueResponse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ResetMailerTest {
    private final SecretsManagerClient secrets = mock(SecretsManagerClient.class);
    private final ResetMailer mailer = new ResetMailer(secrets, new ObjectMapper(), "test-smtp");

    private void secret(String json) {
        when(secrets.getSecretValue(GetSecretValueRequest.builder().secretId("test-smtp").build()))
                .thenReturn(GetSecretValueResponse.builder().secretString(json).build());
    }

    @Test
    void requiresAuthenticatedStartTlsAndUsesLoginAsFrom() {
        secret("""
                {"smtp_user":"from@example.com","smtp_password":"test","user":"ignored"}
                """);
        var smtp = spy(mailer.sender());
        assertEquals("smtp.gmail.com", smtp.getHost());
        assertEquals(587, smtp.getPort());
        assertEquals("test", smtp.getPassword());
        for (String key : new String[]{"auth", "starttls.enable", "starttls.required", "ssl.checkserveridentity"}) {
            assertEquals("true", smtp.getJavaMailProperties().getProperty("mail.smtp." + key));
        }
        var subject = spy(mailer);
        doReturn(smtp).when(subject).sender();
        doNothing().when(smtp).send(any(SimpleMailMessage.class));
        subject.send("buyer@example.com", "code", 10);
        var sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(smtp).send(sent.capture());
        assertEquals("from@example.com", sent.getValue().getFrom());
        assertArrayEquals(new String[]{"buyer@example.com"}, sent.getValue().getTo());
        assertTrue(sent.getValue().getText().contains("code"));
    }

    @Test
    void rejectsMalformedSettingsBeforeConnecting() {
        for (String invalid : new String[]{"{", "{\"smtp_port\":0}", "{\"smtp_port\":65536}",
                "{\"smtp_host\":\" \"}", "{\"smtp_user\":\"buyer@example.com\",\"smtp_password\":\" \"}"}) {
            secret(invalid);
            assertThrows(IllegalStateException.class, mailer::sender);
        }
    }

    @Test
    void acceptsAliasesAndRejectsMissingPassword() {
        for (String alias : new String[]{"username", "user"}) {
            secret("""
                    {"%s":"from@example.com","password":"test","smtp_host":"smtp.example.com","smtp_port":"2525"}
                    """.formatted(alias));
            JavaMailSenderImpl smtp = mailer.sender();
            assertEquals("from@example.com", smtp.getUsername());
            assertEquals("smtp.example.com", smtp.getHost());
            assertEquals(2525, smtp.getPort());
        }
        secret("{}");
        assertThrows(IllegalStateException.class, mailer::sender);
    }
}
