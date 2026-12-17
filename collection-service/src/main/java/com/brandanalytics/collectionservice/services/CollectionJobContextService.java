package com.brandanalytics.collectionservice.services;

import com.brandanalytics.collectionservice.dto.CollectionJobContext;

import java.util.UUID;

public interface CollectionJobContextService {

    CollectionJobContext load(UUID jobId);

}
