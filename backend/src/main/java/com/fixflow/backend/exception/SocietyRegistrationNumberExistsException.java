package com.fixflow.backend.exception;

public class SocietyRegistrationNumberExistsException extends RuntimeException {
    public SocietyRegistrationNumberExistsException(String message) {
        super(message);
    }
}