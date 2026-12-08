package com.brandanalytics.collectionservice.exceptions;

public class MonitoringNotActiveException extends RuntimeException {

    public MonitoringNotActiveException() {
        super("Monitoring not active");
    }
}
