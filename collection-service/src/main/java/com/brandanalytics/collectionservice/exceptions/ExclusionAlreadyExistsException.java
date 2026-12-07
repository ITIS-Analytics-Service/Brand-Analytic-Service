package com.brandanalytics.collectionservice.exceptions;

public class ExclusionAlreadyExistsException extends RuntimeException {

    public ExclusionAlreadyExistsException() {
        super("Exclusion already exists");
    }
}
