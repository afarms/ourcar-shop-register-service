package com.ourcar.register.account.infrastructure.configuration;

import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.gateway.IdentityGateway;
import com.ourcar.register.account.core.usecase.AuthenticateAccountUseCase;
import com.ourcar.register.account.core.usecase.BuyerAccessUseCase;
import com.ourcar.register.account.core.usecase.InitializeAdminUseCase;
import com.ourcar.register.account.core.usecase.RegisterBuyerUseCase;
import com.ourcar.register.account.core.usecase.inputport.AuthenticateAccount;
import com.ourcar.register.account.core.usecase.inputport.RegisterBuyer;
import com.ourcar.register.account.core.valueobject.DocumentFactory;
import com.ourcar.register.account.core.valueobject.DocumentValidator;
import com.ourcar.register.account.infrastructure.security.Argon2PasswordHasher;
import com.ourcar.register.account.infrastructure.validation.CpfDocumentValidator;
import com.ourcar.register.account.interfaceadapter.controller.BuyerController;
import com.ourcar.register.account.presenter.BuyerPresenter;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

@Configuration
class AccountConfiguration {
    @Bean
    DocumentValidator cpfValidator() {
        return new CpfDocumentValidator();
    }

    @Bean
    DocumentFactory documentFactory(List<DocumentValidator> validators) {
        return new DocumentFactory(validators);
    }

    @Bean
    @Profile("local")
    Argon2PasswordHasher passwordHasher() {
        return new Argon2PasswordHasher();
    }

    @Bean
    RegisterBuyer registerBuyer(AccountGateway accounts, IdentityGateway identity, DocumentFactory documents,
                                PlatformTransactionManager transactionManager) {
        var useCase = new RegisterBuyerUseCase(accounts, identity, documents);
        var transaction = new TransactionTemplate(transactionManager);
        return (name, email, password, type, number, profile) ->
                transaction.execute(status -> useCase.execute(name, email, password, type, number, profile));
    }

    @Bean
    @Profile("local")
    SmartInitializingSingleton adminBootstrap(
            AccountGateway accounts, Argon2PasswordHasher passwords, DocumentFactory documents,
            @Value("${register.admin.email}") String email,
            @Value("${register.admin.password}") String password,
            @Value("${register.admin.document-number}") String documentNumber) {
        var initializeAdmin = new InitializeAdminUseCase(accounts, passwords, documents);
        return () -> initializeAdmin.execute(email, password, documentNumber);
    }

    @Bean
    AuthenticateAccount authenticateAccount(AccountGateway accounts, IdentityGateway identity) {
        return new AuthenticateAccountUseCase(accounts, identity);
    }

    @Bean
    BuyerController buyerController(RegisterBuyer register, AccountGateway accounts) {
        return new BuyerController(register, new BuyerAccessUseCase(accounts), new BuyerPresenter());
    }
}
