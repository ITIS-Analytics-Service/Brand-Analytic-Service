package com.brandanalytics.collectionservice.schedulers;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CollectionJobProcessorImpl implements CollectionJobProcessor {

    @Override
    public void process(UUID jobId) {

    }
}
