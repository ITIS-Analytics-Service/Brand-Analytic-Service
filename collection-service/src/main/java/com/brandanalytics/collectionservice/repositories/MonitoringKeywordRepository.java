package com.brandanalytics.collectionservice.repositories;

import com.brandanalytics.collectionservice.models.monitorings.MonitoringKeyword;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MonitoringKeywordRepository extends JpaRepository<MonitoringKeyword, UUID> {

    List<MonitoringKeyword> findAllByMonitoringConfig_Id(UUID configId);

    void deleteAllByMonitoringConfig_Id(UUID configId);
}
