package com.example.holidays.exception;

import java.util.Collection;

public class UnsupportedFileFormatException extends RuntimeException {

    public UnsupportedFileFormatException(String filename, Collection<String> supportedFormats) {
        super("Cannot import '" + filename + "'. Supported formats: " + String.join(", ", supportedFormats));
    }
}
