package com.brandanalytics.collectionservice.exceptions;

public class UserConfigNotFoundException extends RuntimeException {

    public UserConfigNotFoundException(String message) {
        super(message);
    }

    public UserConfigNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
