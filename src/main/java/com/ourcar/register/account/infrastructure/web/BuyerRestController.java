package com.ourcar.register.account.infrastructure.web;

import com.ourcar.register.account.core.valueobject.DocumentType;
import com.ourcar.register.account.interfaceadapter.controller.BuyerController;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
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
        var buyer = controller.register(request.name(), request.email(), request.password(),
                request.document().type(), request.document().number());
        return new BuyerResponse(buyer.id(), buyer.name(), buyer.email());
    }

    public record BuyerRequest(String name, String email, String password,
                               @NotNull @Valid DocumentRequest document) {
        @Override
        public String toString() {
            return "BuyerRequest";
        }
    }

    public record DocumentRequest(@NotNull DocumentType type, String number) {
    }

    public record BuyerResponse(UUID id, String name, String email) {
    }
}
