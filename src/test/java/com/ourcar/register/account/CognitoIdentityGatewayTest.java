package com.ourcar.register.account;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.exception.IdentityException;
import com.ourcar.register.account.core.valueobject.Email;
import com.ourcar.register.account.infrastructure.security.CognitoIdentityGateway;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.*;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CognitoIdentityGatewayTest {
    private final CognitoIdentityProviderClient client = mock(CognitoIdentityProviderClient.class);
    private final CognitoIdentityGateway gateway = new CognitoIdentityGateway(client, "pool-id", "app-client");
    private final Account buyer = new Account(UUID.randomUUID(), "Ana Silva", new Email("ana@example.com"),
            null, AccountRole.BUYER, "buyer-sub", null);

    @Test
    void signUpSendsOnlyCredentialsAndEmailToCognito() {
        //arrange
        when(client.signUp(ArgumentMatchers.<Consumer<SignUpRequest.Builder>>any())).thenAnswer(call -> {
            var request = request(call.getArgument(0), SignUpRequest.builder()).build();
            assertThat(request.clientId()).isEqualTo("app-client");
            assertThat(request.username()).isEqualTo("ana@example.com");
            assertThat(request.password()).isEqualTo("Example#123");
            assertThat(request.userAttributes()).containsExactly(attribute("email", "ana@example.com"));
            return SignUpResponse.builder().userSub("buyer-sub").build();
        });
        //act
        var registration = gateway.signUp(buyer, "Example#123");
        //assert
        assertThat(registration.subject()).isEqualTo("buyer-sub");
        assertThat(registration.passwordHash()).isNull();
    }

    @Test
    void confirmationAddsOnlyCustomerAfterCheckingVerifiedSubject() {
        //arrange
        when(client.adminGetUser(ArgumentMatchers.<Consumer<AdminGetUserRequest.Builder>>any()))
                .thenReturn(user("buyer-sub", false), user("buyer-sub", true));
        when(client.confirmSignUp(ArgumentMatchers.<Consumer<ConfirmSignUpRequest.Builder>>any())).thenAnswer(call -> {
            var request = request(call.getArgument(0), ConfirmSignUpRequest.builder()).build();
            assertThat(request.confirmationCode()).isEqualTo("123456");
            assertThat(request.forceAliasCreation()).isFalse();
            return ConfirmSignUpResponse.builder().build();
        });
        when(client.adminAddUserToGroup(ArgumentMatchers.<Consumer<AdminAddUserToGroupRequest.Builder>>any())).thenAnswer(call -> {
            var request = request(call.getArgument(0), AdminAddUserToGroupRequest.builder()).build();
            assertThat(request.groupName()).isEqualTo("CUSTOMER");
            assertThat(request.username()).isEqualTo("buyer-sub");
            assertThat(request.userPoolId()).isEqualTo("pool-id");
            return AdminAddUserToGroupResponse.builder().build();
        });
        //act
        gateway.confirm(buyer, "123456");
        //verify
        verify(client).adminAddUserToGroup(ArgumentMatchers.<Consumer<AdminAddUserToGroupRequest.Builder>>any());
    }

    @Test
    void rejectsConfirmationForDifferentSubject() {
        //arrange
        when(client.adminGetUser(ArgumentMatchers.<Consumer<AdminGetUserRequest.Builder>>any()))
                .thenReturn(user("different-sub", true));
        //act
        var error = catchThrowable(() -> gateway.confirm(buyer, "123456"));

        //assert
        assertThat(error).isInstanceOf(IdentityException.class);
        //verify
        verify(client, never()).adminAddUserToGroup(ArgumentMatchers.<Consumer<AdminAddUserToGroupRequest.Builder>>any());
    }

    @Test
    void signInReturnsCognitoTokensWithoutRenderingTheirValues() {
        //arrange
        when(client.initiateAuth(ArgumentMatchers.<Consumer<InitiateAuthRequest.Builder>>any())).thenAnswer(call -> {
            var request = request(call.getArgument(0), InitiateAuthRequest.builder()).build();
            assertThat(request.authFlow()).isEqualTo(AuthFlowType.USER_PASSWORD_AUTH);
            assertThat(request.authParameters()).isEqualTo(Map.of("USERNAME", "ana@example.com", "PASSWORD", "Example#123"));
            return InitiateAuthResponse.builder().authenticationResult(AuthenticationResultType.builder()
                    .accessToken("secret-access").idToken("secret-id").refreshToken("secret-refresh").expiresIn(3600)
                    .tokenType("Bearer").build()).build();
        });
        //act
        var tokens = gateway.signIn(buyer.email(), "Example#123");
        //assert
        assertThat(tokens.accessToken()).isEqualTo("secret-access");
        assertThat(tokens.toString()).doesNotContain("secret-access", "secret-id", "secret-refresh");
    }

    @Test
    void stripsAwsErrorDetails() {
        //arrange
        when(client.initiateAuth(ArgumentMatchers.<Consumer<InitiateAuthRequest.Builder>>any()))
                .thenThrow(NotAuthorizedException.builder().message("sensitive@example.com").build());
        //act
        var error = catchThrowable(() -> gateway.signIn(buyer.email(), "Example#123"));

        //assert
        assertThat(error).isInstanceOf(IdentityException.class).hasMessage("UNAUTHENTICATED").hasNoCause();
    }

    private AdminGetUserResponse user(String subject, boolean verified) {
        return AdminGetUserResponse.builder().username(subject).enabled(true)
                .userStatus(verified ? UserStatusType.CONFIRMED : UserStatusType.UNCONFIRMED)
                .userAttributes(attribute("sub", subject), attribute("email_verified", Boolean.toString(verified))).build();
    }

    private AttributeType attribute(String name, String value) {
        return AttributeType.builder().name(name).value(value).build();
    }

    private <B> B request(Consumer<B> configure, B builder) {
        configure.accept(builder);
        return builder;
    }
}
