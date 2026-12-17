package com.brandanalytics.collectionservice.models.monitorings;

import com.brandanalytics.collectionservice.models.Source;
import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "monitoring_config_sources")
public class MonitoringConfigSource {

    @EmbeddedId
    private MonitoringConfigSourceId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("configId")
    @JoinColumn(name = "config_id", nullable = false)
    private MonitoringConfig config;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("sourceCode")
    @JoinColumn(name = "source_code", nullable = false)
    private Source source;

}
