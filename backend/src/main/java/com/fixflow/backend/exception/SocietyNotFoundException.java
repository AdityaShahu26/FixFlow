package com.fixflow.backend.exception;

public class SocietyNotFoundException extends RuntimeException {
    public SocietyNotFoundException(String message) {
        super(message);
    }
}