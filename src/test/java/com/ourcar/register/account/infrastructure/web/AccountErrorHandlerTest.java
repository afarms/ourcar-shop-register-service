package com.ourcar.register.account.infrastructure.web;

import com.ourcar.register.account.core.usecase.inputport.AuthenticateAccount;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountErrorHandlerTest {
    @Test
    void unsupportedMethodUsesProblemDetailAndPreservesAllowHeader() throws Exception {
        //arrange
        var mvc = MockMvcBuilders.standaloneSetup(new AuthRestController(mock(AuthenticateAccount.class)))
                .setControllerAdvice(new AccountErrorHandler()).build();

        //act
        var result = mvc.perform(get("/api/v1/auth/login"));

        //assert
        result.andExpect(status().isMethodNotAllowed())
                .andExpect(header().string(HttpHeaders.ALLOW, "POST"))
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void malformedJsonUsesSanitizedProblemDetail() throws Exception {
        //arrange
        var mvc = MockMvcBuilders.standaloneSetup(new AuthRestController(mock(AuthenticateAccount.class)))
                .setControllerAdvice(new AccountErrorHandler()).build();

        //act
        var result = mvc.perform(post("/api/v1/auth/login").contentType("application/json")
                        .content("{\"password\": secretSample}"));

        //assert
        result.andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.detail").value("Dados da requisição inválidos."))
                .andExpect(content().string(not(containsString("secretSample"))));
    }

    @Test
    void responseDoesNotEchoValidationMessagesOrCredentials() throws Exception {
        //arrange
        var authentication = mock(AuthenticateAccount.class);
        when(authentication.signIn("ana@example.com", "secret-sample"))
                .thenThrow(new IllegalArgumentException("Invalid value ana@example.com secret-sample"));
        var mvc = MockMvcBuilders.standaloneSetup(new AuthRestController(authentication))
                .setControllerAdvice(new AccountErrorHandler()).build();
        //act
        var result = mvc.perform(post("/api/v1/auth/login").contentType("application/json")
                        .content("""
                                {"email":"ana@example.com","password":"secret-sample"}
                                """));

        //assert
        result.andExpect(status().isBadRequest())
                .andExpect(content().string(not(containsString("ana@example.com"))))
                .andExpect(content().string(not(containsString("secret-sample"))));
    }
}
