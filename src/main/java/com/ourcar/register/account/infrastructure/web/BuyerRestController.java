package com.ourcar.register.account.infrastructure.web;

import com.ourcar.register.account.core.usecase.inputport.BuyerAccess.Actor;
import com.ourcar.register.account.core.valueobject.BuyerProfile;
import com.ourcar.register.account.core.valueobject.DocumentType;
import com.ourcar.register.account.interfaceadapter.controller.BuyerController;
import com.ourcar.register.account.interfaceadapter.dto.BuyerData;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/buyers")
public class BuyerRestController {
    private final BuyerController controller;

    public BuyerRestController(BuyerController controller) {
        this.controller = controller;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BuyerResponse register(@Valid @RequestBody BuyerRequest request) {
        var buyer = controller.register(request.name(), request.email(), request.password(), request.document().type(),
                request.document().number(), new BuyerProfile(request.phone(), request.billingAddress(), request.pickupDocument()));
        return new BuyerResponse(buyer.id(), buyer.name(), buyer.email());
    }

    @GetMapping("/{id}")
    @SecurityRequirement(name = "Bearer")
    public BuyerData read(@PathVariable UUID id, JwtAuthenticationToken authentication) {
        return controller.read(id, actor(authentication));
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name = "Bearer")
    public BuyerData update(@PathVariable UUID id, JwtAuthenticationToken authentication,
                            @Valid @RequestBody UpdateRequest request) {
        return controller.update(id, actor(authentication), request.name(),
                new BuyerProfile(request.phone(), request.billingAddress(), request.pickupDocument()));
    }

    private Actor actor(JwtAuthenticationToken authentication) {
        var authorities = authentication.getAuthorities();
        return new Actor(authentication.getToken().getSubject(),
                authorities.stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_CUSTOMER")),
                authorities.stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN")));
    }

    public record BuyerRequest(String name, String email, String password, @Valid @NotNull DocumentRequest document,
                               String phone, BuyerProfile.BillingAddress billingAddress,
                               BuyerProfile.PickupDocument pickupDocument) {
        @Override
        public String toString() {
            return "BuyerRequest[REDACTED]";
        }
    }

    public record UpdateRequest(String name, String phone, BuyerProfile.BillingAddress billingAddress,
                                BuyerProfile.PickupDocument pickupDocument) {
        @Override
        public String toString() {
            return "UpdateRequest[REDACTED]";
        }
    }

    public record DocumentRequest(@NotNull DocumentType type, String number) {
        @Override
        public String toString() {
            return "DocumentRequest[REDACTED]";
        }
    }

    public record BuyerResponse(UUID id, String name, String email) {
        @Override
        public String toString() {
            return "BuyerResponse[id=" + id + ", personalData=REDACTED]";
        }
    }
}
