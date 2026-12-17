package com.brandanalytics.collectionservice.schedulers;

import java.util.UUID;

public interface JobProcessor {

    void process(UUID jobId);

}
