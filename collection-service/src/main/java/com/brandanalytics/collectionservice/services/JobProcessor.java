package com.brandanalytics.collectionservice.services;

import java.util.UUID;

public interface JobProcessor {

    void process(UUID jobId);

}
