package com.brandanalytics.collectionservice.exceptions;

public class MonitoringSourcesNotFoundException extends RuntimeException {

    public MonitoringSourcesNotFoundException() {
        super("Monitoring sources not found");
    }
}
