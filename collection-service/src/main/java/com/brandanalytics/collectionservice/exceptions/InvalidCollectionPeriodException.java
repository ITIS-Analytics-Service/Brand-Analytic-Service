package com.brandanalytics.collectionservice.exceptions;

public class InvalidCollectionPeriodException extends RuntimeException {

    public InvalidCollectionPeriodException(String message) {
        super(message);
    }

    public InvalidCollectionPeriodException(String message, Throwable cause) {
        super(message, cause);
    }
}
