package com.brandanalytics.collectionservice.exceptions;

public class MonitoringKeywordsNotFoundException extends RuntimeException {

    public MonitoringKeywordsNotFoundException() {
        super("There isn't config's keywords");
    }
}
