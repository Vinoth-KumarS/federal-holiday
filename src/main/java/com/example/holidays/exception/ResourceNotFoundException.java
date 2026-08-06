package com.example.holidays.exception;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException country(String code) {
        return new ResourceNotFoundException("Country '" + code + "' is not supported");
    }

    public static ResourceNotFoundException holiday(Long id) {
        return new ResourceNotFoundException("Holiday " + id + " was not found");
    }
}
