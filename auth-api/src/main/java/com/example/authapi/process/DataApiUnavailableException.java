package com.example.authapi.process;

public class DataApiUnavailableException extends RuntimeException {

    public DataApiUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
