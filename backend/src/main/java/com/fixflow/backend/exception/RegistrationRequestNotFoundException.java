package com.fixflow.backend.exception;

public class RegistrationRequestNotFoundException extends RuntimeException {
    public RegistrationRequestNotFoundException(String message) {
        super(message);
    }
}
