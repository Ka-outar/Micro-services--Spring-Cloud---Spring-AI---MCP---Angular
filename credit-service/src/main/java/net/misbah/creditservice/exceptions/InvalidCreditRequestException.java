package net.misbah.creditservice.exceptions;

public class InvalidCreditRequestException extends RuntimeException {
    public InvalidCreditRequestException(String message) {
        super(message);
    }
}
