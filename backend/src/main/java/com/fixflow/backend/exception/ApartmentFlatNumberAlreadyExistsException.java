package com.fixflow.backend.exception;

public class ApartmentFlatNumberAlreadyExistsException extends RuntimeException {
    public ApartmentFlatNumberAlreadyExistsException(String message) {
        super(message);
    }
}