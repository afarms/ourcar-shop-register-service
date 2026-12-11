package com.ourcar.register.account.infrastructure.security;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.exception.AccountConflictException;
import com.ourcar.register.account.core.exception.IdentityException;
import com.ourcar.register.account.core.exception.IdentityException.Kind;
import com.ourcar.register.account.core.gateway.IdentityGateway;
import com.ourcar.register.account.core.valueobject.Email;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminGetUserResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AttributeType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AuthFlowType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.CodeMismatchException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ExpiredCodeException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.InvalidParameterException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.InvalidPasswordException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.LimitExceededException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.NotAuthorizedException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.TooManyRequestsException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserNotConfirmedException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserNotFoundException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserStatusType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UsernameExistsException;

import java.util.Map;

public final class CognitoIdentityGateway implements IdentityGateway {
    private final CognitoIdentityProviderClient client;
    private final String poolId;
    private final String clientId;

    public CognitoIdentityGateway(CognitoIdentityProviderClient client, String poolId, String clientId) {
        this.client = client;
        this.poolId = poolId;
        this.clientId = clientId;
    }

    @Override
    public Registration signUp(Account buyer, String password) {
        String email = buyer.email().value();
        try {
            var result = client.signUp(request -> request.clientId(clientId).username(email).password(password)
                    .userAttributes(AttributeType.builder().name("email").value(email).build()));
            return new Registration(result.userSub(), null);
        } catch (UsernameExistsException exception) {
            throw new AccountConflictException();
        } catch (InvalidParameterException | InvalidPasswordException exception) {
            throw new IdentityException(Kind.INVALID_REQUEST);
        } catch (SdkException exception) {
            throw unavailable(exception);
        }
    }

    @Override
    public void confirm(Account buyer, String code) {
        try {
            // In an email-username pool, the immutable Cognito username is the SignUp subject.
            var user = lookup(buyer.subject());
            if (!boundToBuyer(user, buyer)) {
                throw new IdentityException(Kind.INVALID_REQUEST);
            }
            if (!confirmed(user)) {
                try {
                    client.confirmSignUp(request -> request.clientId(clientId).username(buyer.email().value())
                            .confirmationCode(code).forceAliasCreation(false));
                } catch (NotAuthorizedException exception) {
                    // Another request may have confirmed the same identity concurrently.
                    if (!confirmed(lookup(buyer.subject()))) {
                        throw exception;
                    }
                }
            }
            var verified = lookup(buyer.subject());
            if (!boundToBuyer(verified, buyer) || !confirmed(verified)) {
                throw new IdentityException(Kind.INVALID_REQUEST);
            }
            client.adminAddUserToGroup(request -> request.userPoolId(poolId)
                    .username(verified.username()).groupName("CUSTOMER"));
        } catch (CodeMismatchException | ExpiredCodeException | UserNotFoundException
                 | InvalidParameterException | NotAuthorizedException exception) {
            throw new IdentityException(Kind.INVALID_REQUEST);
        } catch (SdkException exception) {
            throw unavailable(exception);
        }
    }

    private AdminGetUserResponse lookup(String subject) {
        return client.adminGetUser(request -> request.userPoolId(poolId).username(subject));
    }

    private boolean boundToBuyer(AdminGetUserResponse user, Account buyer) {
        return user.userAttributes().stream()
                .anyMatch(attribute -> "sub".equals(attribute.name()) && buyer.subject().equals(attribute.value()));
    }

    private boolean confirmed(AdminGetUserResponse user) {
        return Boolean.TRUE.equals(user.enabled()) && user.userStatus() == UserStatusType.CONFIRMED
                && user.userAttributes().stream().anyMatch(attribute ->
                attribute.name().equals("email_verified") && attribute.value().equals("true"));
    }

    @Override
    public Tokens signIn(Email email, String password) {
        try {
            var response = client.initiateAuth(request -> request.clientId(clientId)
                    .authFlow(AuthFlowType.USER_PASSWORD_AUTH)
                    .authParameters(Map.of("USERNAME", email.value(), "PASSWORD", password)));
            var result = response.authenticationResult();
            if (result == null || result.accessToken() == null || result.idToken() == null || result.expiresIn() == null) {
                throw new IdentityException(Kind.CHALLENGE_REQUIRED);
            }
            return new Tokens(result.accessToken(), result.idToken(), result.refreshToken(),
                    result.expiresIn(), result.tokenType());
        } catch (UserNotConfirmedException exception) {
            throw new IdentityException(Kind.CONFIRMATION_REQUIRED);
        } catch (NotAuthorizedException | UserNotFoundException | InvalidParameterException exception) {
            throw new IdentityException(Kind.UNAUTHENTICATED);
        } catch (SdkException exception) {
            throw unavailable(exception);
        }
    }

    private IdentityException unavailable(SdkException exception) {
        return new IdentityException(exception instanceof TooManyRequestsException || exception instanceof LimitExceededException
                ? Kind.THROTTLED : Kind.UNAVAILABLE);
    }
}
