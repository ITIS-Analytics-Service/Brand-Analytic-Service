package com.brandanalytics.collectionservice.schedulers;

import java.util.UUID;

public interface CollectionJobProcessor {

    void process(UUID jobId);
}
