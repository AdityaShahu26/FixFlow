package com.fixflow.backend.exception;

public class RegistrationRequestAlreadyReviewedException extends RuntimeException {
    public RegistrationRequestAlreadyReviewedException(String message) {
        super(message);
    }
}