package net.misbah.creditservice.exceptions;

public class AlreadyDecidedException extends RuntimeException {
    public AlreadyDecidedException(String message) {
        super(message);
    }
}
