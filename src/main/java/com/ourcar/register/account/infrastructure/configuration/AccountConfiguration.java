package com.ourcar.register.account.infrastructure.configuration;

import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.gateway.PasswordHasher;
import com.ourcar.register.account.core.usecase.InitializeAdminUseCase;
import com.ourcar.register.account.core.usecase.RegisterBuyerUseCase;
import com.ourcar.register.account.core.usecase.inputport.InitializeAdmin;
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
    PasswordHasher passwordHasher() {
        return new Argon2PasswordHasher();
    }

    @Bean
    RegisterBuyer registerBuyer(AccountGateway accounts, PasswordHasher passwords, DocumentFactory documents) {
        return new RegisterBuyerUseCase(accounts, passwords, documents);
    }

    @Bean
    InitializeAdmin initializeAdmin(AccountGateway accounts, PasswordHasher passwords, DocumentFactory documents) {
        return new InitializeAdminUseCase(accounts, passwords, documents);
    }

    @Bean
    SmartInitializingSingleton adminBootstrap(
            InitializeAdmin initializeAdmin,
            @Value("${register.admin.email}") String email,
            @Value("${register.admin.password}") String password,
            @Value("${register.admin.document-number}") String documentNumber) {
        return () -> initializeAdmin.execute(email, password, documentNumber);
    }

    @Bean
    BuyerController buyerController(RegisterBuyer registerBuyer) {
        return new BuyerController(registerBuyer, new BuyerPresenter());
    }
}
