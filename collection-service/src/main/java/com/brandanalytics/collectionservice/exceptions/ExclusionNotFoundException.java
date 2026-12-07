package com.brandanalytics.collectionservice.exceptions;

public class ExclusionNotFoundException extends RuntimeException {

    public ExclusionNotFoundException() {
        super("Exclusion not found");
    }
}
