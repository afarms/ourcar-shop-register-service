package com.ourcar.register;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ourcar.register.account.infrastructure.security.ResetMailer;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.MailSendException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.security.KeyPairGenerator;
import java.util.Base64;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@ActiveProfiles("prod")
@SpringBootTest(properties = {
        "register.auth.region=us-east-1", "register.auth.issuer=https://register.example.com",
        "spring.datasource.hikari.data-source-properties.sslrootcert="
})
@AutoConfigureMockMvc
class RegisterIT {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) throws Exception {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        var keys = KeyPairGenerator.getInstance("RSA");
        keys.initialize(2048);
        var key = Base64.getEncoder().encodeToString(keys.generateKeyPair().getPrivate().getEncoded());
        registry.add("register.auth.private-key", () -> key);
    }

    @Autowired MockMvc api;
    @Autowired ObjectMapper json;
    @MockitoBean ResetMailer mailer;

    private static final String EMAIL = "ana@example.com";
    private static final String RESET = "/api/v1/auth/password-reset/";

    private ResultActions submit(String url, Map<String, String> body) throws Exception {
        return api.perform(post(url).contentType(APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    @Test
    void publishesDiscoveryAndOnlyPublicRsaMaterial() throws Exception {
        api.perform(get("/api/v1/auth/.well-known/openid-configuration"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.issuer").value("https://register.example.com"))
                .andExpect(jsonPath("$.jwks_uri").value("https://register.example.com/.well-known/jwks.json"));
        api.perform(get("/api/v1/auth/.well-known/jwks.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys[0].kty").value("RSA"))
                .andExpect(jsonPath("$.keys[0].n").isNotEmpty())
                .andExpect(jsonPath("$.keys[0].d").doesNotExist())
                .andExpect(jsonPath("$.keys[0].p").doesNotExist())
                .andExpect(jsonPath("$.keys[0].q").doesNotExist());
    }

    @Test
    void unknownEmailDoesNotDiscloseAccountExistence() throws Exception {
        submit(RESET + "request", Map.of("email", "unknown@example.com")).andExpect(status().isAccepted());
        verifyNoInteractions(mailer);
    }

    @Test
    void failedDeliveryRollsBackAndOnlyOneSuccessfulCodeCanBeConsumed() throws Exception {
        var buyer = api.perform(post("/api/v1/buyers").contentType(APPLICATION_JSON).content("""
                {
                  "name":"Ana Silva","email":"ana@example.com","password":"Exemplo#123",
                  "document":{"type":"CPF","number":"529.982.247-25"},"phone":"+5511999999999",
                  "billingAddress":{"street":"Rua Exemplo","number":"10","district":"Centro",
                                    "city":"Sao Paulo","state":"SP","postalCode":"01310-100"},
                  "pickupDocument":{"type":"CNH","number":"123456789"}
                }
                """)).andExpect(status().isCreated()).andReturn().getResponse();
        var id = json.readTree(buyer.getContentAsByteArray()).get("id").asText();
        var request = Map.of("email", EMAIL);
        doThrow(new MailSendException("unavailable")).doNothing().when(mailer)
                .send(eq(EMAIL), anyString(), eq(15L));
        submit(RESET + "request", request).andExpect(status().isServiceUnavailable());
        submit(RESET + "request", request).andExpect(status().isAccepted());
        submit(RESET + "request", request).andExpect(status().isAccepted());
        var codes = ArgumentCaptor.forClass(String.class);
        verify(mailer, times(2)).send(eq(EMAIL), codes.capture(), eq(15L));

        var confirmation = Map.of("email", EMAIL, "code", codes.getValue(), "password", "Updated#456");
        submit(RESET + "confirm", confirmation).andExpect(status().isNoContent());
        submit(RESET + "confirm", confirmation).andExpect(status().isBadRequest());
        submit("/api/v1/auth/login", Map.of("email", EMAIL, "password", "Exemplo#123"))
                .andExpect(status().isUnauthorized());
        var login = submit("/api/v1/auth/login", Map.of("email", EMAIL, "password", "Updated#456"))
                .andExpect(status().isOk()).andReturn().getResponse();
        var token = json.readTree(login.getContentAsByteArray()).get("accessToken").asText();
        var authorization = "Bearer " + token;
        api.perform(get("/api/v1/buyers/{id}", id)).andExpect(status().isUnauthorized());
        api.perform(put("/api/v1/buyers/{id}", id).header("Authorization", authorization)
                .contentType(APPLICATION_JSON).content("""
                    {
                      "name":"Ana Souza","phone":"+5511999999999",
                      "billingAddress":{"street":"Rua Nova","number":"20","complement":"Apto 2",
                                        "district":"Centro","city":"Sao Paulo","state":"sp","postalCode":"01310-100"},
                      "pickupDocument":{"type":"RG","number":"123456789"}
                    }
                    """)).andExpect(status().isOk());
        api.perform(get("/api/v1/buyers/{id}", id).header("Authorization", authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.name").value("Ana Souza"));
    }
}
