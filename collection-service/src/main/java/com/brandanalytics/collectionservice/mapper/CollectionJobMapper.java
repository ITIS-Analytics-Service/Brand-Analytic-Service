package com.brandanalytics.collectionservice.mapper;

import com.brandanalytics.collectionservice.dto.responses.CollectionJobDetailsResponse;
import com.brandanalytics.collectionservice.dto.responses.CollectionJobResponse;
import com.brandanalytics.collectionservice.models.collection_job.CollectionJob;
import com.brandanalytics.collectionservice.models.collection_job.CollectionJobSource;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CollectionJobMapper {

    public CollectionJobResponse toResponse(CollectionJob job) {
        return new CollectionJobResponse(
                job.getId(),
                job.getTriggerType(),
                job.getStatus(),
                job.getRequestedSince(),
                job.getRequestedUntil(),
                job.getCreatedAt(),
                new CollectionJobResponse.Links(
                        "/monitoring-jobs/" + job.getId()
                ));
    }

    public CollectionJobDetailsResponse toDetailsResponse(
            CollectionJob job,
            List<CollectionJobSource> sources) {
        List<CollectionJobDetailsResponse.SourceResult> sourceResults = sources.stream()
                .map(source -> new CollectionJobDetailsResponse.SourceResult(
                        source.getSourceCode(),
                        source.getStatus(),
                        source.getStartedAt(),
                        source.getFinishedAt(),
                        source.getMentionsFound(),
                        source.getErrorMessage()
                ))
                .toList();

        return new CollectionJobDetailsResponse(
                job.getId(),
                job.getTriggerType(),
                job.getStatus(),
                job.getRequestedSince(),
                job.getRequestedUntil(),
                job.getCreatedAt(),
                job.getStartedAt(),
                job.getFinishedAt(),
                job.getErrorMessage(),
                sourceResults);
    }
}
