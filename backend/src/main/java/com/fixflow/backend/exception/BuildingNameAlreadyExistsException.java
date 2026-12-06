package com.fixflow.backend.exception;

public class BuildingNameAlreadyExistsException extends RuntimeException {
    public BuildingNameAlreadyExistsException(String message) {
        super(message);
    }
}