package com.brandanalytics.collectionservice.exceptions;

public class UserConfigNotFoundException extends RuntimeException {

    public UserConfigNotFoundException() {
        super("User doesn't have monitoring config");
    }

    public UserConfigNotFoundException(String message) {
        super(message);
    }

    public UserConfigNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
