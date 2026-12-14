package com.fixflow.backend.exception;

public class JoinRequestAlreadyDecidedException extends RuntimeException {
    public JoinRequestAlreadyDecidedException(String message) {
        super(message);
    }
}