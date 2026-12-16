package net.misbah.creditservice.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class RestExceptionHandler {

    @ExceptionHandler(InvalidCreditRequestException.class)
    public ResponseEntity<Map<String, String>> invalid(InvalidCreditRequestException e) {
        return build(HttpStatus.BAD_REQUEST, e);
    }

    @ExceptionHandler(CreditRequestNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(CreditRequestNotFoundException e) {
        return build(HttpStatus.NOT_FOUND, e);
    }

    @ExceptionHandler(AlreadyDecidedException.class)
    public ResponseEntity<Map<String, String>> conflict(AlreadyDecidedException e) {
        return build(HttpStatus.CONFLICT, e);
    }

    @ExceptionHandler(ForbiddenOperationException.class)
    public ResponseEntity<Map<String, String>> forbidden(ForbiddenOperationException e) {
        return build(HttpStatus.FORBIDDEN, e);
    }

    private ResponseEntity<Map<String, String>> build(HttpStatus status, RuntimeException e) {
        return ResponseEntity.status(status).body(Map.of("error", e.getMessage()));
    }
}
