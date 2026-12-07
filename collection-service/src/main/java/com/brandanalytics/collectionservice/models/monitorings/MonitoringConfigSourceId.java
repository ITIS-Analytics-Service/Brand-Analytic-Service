package com.brandanalytics.collectionservice.models.monitorings;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class MonitoringConfigSourceId implements Serializable {

    @Column(name = "config_id")
    private UUID configId;

    @Column(name = "source_code")
    private String sourceCode;
}
