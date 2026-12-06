package com.fixflow.backend.exception;

public class SocietyAccessDeniedException extends RuntimeException {
    public SocietyAccessDeniedException(String message) {
        super(message);
    }
}