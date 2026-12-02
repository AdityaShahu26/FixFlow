package com.fixflow.backend.exception;

public class PendingRegistrationRequestExistsException extends RuntimeException {
    public PendingRegistrationRequestExistsException(String message) {
        super(message);
    }
}