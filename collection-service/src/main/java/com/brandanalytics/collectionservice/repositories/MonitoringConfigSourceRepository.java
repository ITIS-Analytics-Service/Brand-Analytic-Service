package com.brandanalytics.collectionservice.repositories;

import com.brandanalytics.collectionservice.models.monitorings.MonitoringConfigSource;
import com.brandanalytics.collectionservice.models.monitorings.MonitoringConfigSourceId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MonitoringConfigSourceRepository 
        extends JpaRepository<MonitoringConfigSource, MonitoringConfigSourceId> {

    List<MonitoringConfigSource> findAllByConfig_Id(UUID configId);

    void deleteAllByConfig_Id(UUID configId);
}
