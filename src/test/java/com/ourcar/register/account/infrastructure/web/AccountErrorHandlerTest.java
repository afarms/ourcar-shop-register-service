package com.ourcar.register.account.infrastructure.web;

import com.ourcar.register.account.core.usecase.inputport.AuthenticateAccount;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountErrorHandlerTest {
    @Test
    void responseDoesNotEchoValidationMessagesOrCredentials() throws Exception {
        var authentication = mock(AuthenticateAccount.class);
        when(authentication.signIn("ana@example.com", "secret-sample"))
                .thenThrow(new IllegalArgumentException("Invalid value ana@example.com secret-sample"));
        var mvc = MockMvcBuilders.standaloneSetup(new AuthRestController(authentication))
                .setControllerAdvice(new AccountErrorHandler()).build();
        mvc.perform(post("/api/v1/auth/login").contentType("application/json")
                        .content("""
                                {"email":"ana@example.com","password":"secret-sample"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(containsString("ana@example.com"))))
                .andExpect(content().string(not(containsString("secret-sample"))));
    }
}
