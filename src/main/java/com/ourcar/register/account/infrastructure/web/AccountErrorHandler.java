package com.ourcar.register.account.infrastructure.web;

import com.ourcar.register.account.core.exception.AccountConflictException;
import com.ourcar.register.account.core.exception.BuyerFieldValidationException;
import com.ourcar.register.account.core.exception.BuyerNotFoundException;
import com.ourcar.register.account.core.exception.IdentityException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;

@RestControllerAdvice
class AccountErrorHandler extends ResponseEntityExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(AccountErrorHandler.class);

    @ExceptionHandler(AccountConflictException.class)
    ProblemDetail conflict() {
        return problem(HttpStatus.CONFLICT, "Cadastro em conflito com uma conta existente.");
    }

    @ExceptionHandler(BuyerNotFoundException.class)
    ProblemDetail notFound() {
        return problem(HttpStatus.NOT_FOUND, "Comprador não encontrado.");
    }

    @ExceptionHandler(BuyerFieldValidationException.class)
    ProblemDetail invalidBuyerField(BuyerFieldValidationException exception) {
        var detail = problem(HttpStatus.BAD_REQUEST, exception.getMessage());
        detail.setProperty("field", exception.field());
        return detail;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalidRequest() {
        return problem(HttpStatus.BAD_REQUEST, "Dados da requisição inválidos.");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(exception, invalidRequest(), headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var detail = exception.getMostSpecificCause() instanceof BuyerFieldValidationException validation
                ? invalidBuyerField(validation) : invalidRequest();
        return handleExceptionInternal(exception, detail, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(exception, invalidRequest(), headers, status, request);
    }

    @ExceptionHandler(IdentityException.class)
    ProblemDetail identityFailure(IdentityException exception) {
        return switch (exception.kind()) {
            case INVALID_REQUEST -> invalidRequest();
            case UNAUTHENTICATED -> problem(HttpStatus.UNAUTHORIZED, "Credenciais inválidas.");
            case CONFIRMATION_REQUIRED -> problem(HttpStatus.FORBIDDEN, "Confirme o acesso por e-mail.");
            case CHALLENGE_REQUIRED -> problem(HttpStatus.FORBIDDEN, "Autenticação exige uma etapa adicional.");
            case THROTTLED -> problem(HttpStatus.TOO_MANY_REQUESTS, "Limite de tentativas atingido.");
            case UNAVAILABLE -> {
                LOG.warn("Serviço de identidade indisponível.");
                yield problem(HttpStatus.SERVICE_UNAVAILABLE, "Serviço de identidade indisponível.");
            }
        };
    }

    private ProblemDetail problem(HttpStatus status, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setInstance(URI.create("urn:ourcar:register:error"));
        return problem;
    }

    @ExceptionHandler({org.springframework.dao.DataAccessException.class,
            org.springframework.transaction.TransactionException.class, IllegalStateException.class})
    ProblemDetail persistenceFailure() {
        LOG.error("Falha interna na operação de cadastro.");
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Falha interna na operação de cadastro.");
    }
}
