package com.brandanalytics.collectionservice.services;

import java.util.UUID;

public interface CollectionJobClaimService {

    boolean claim(UUID jobId);

    boolean release(UUID jobId);
}
