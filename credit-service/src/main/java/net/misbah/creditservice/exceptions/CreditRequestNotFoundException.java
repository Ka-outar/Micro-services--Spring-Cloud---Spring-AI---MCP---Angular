package net.misbah.creditservice.exceptions;

public class CreditRequestNotFoundException extends RuntimeException {
    public CreditRequestNotFoundException(String message) {
        super(message);
    }
}
