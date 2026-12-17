package com.brandanalytics.collectionservice.repositories;

import com.brandanalytics.collectionservice.models.Source;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface SourceRepository extends JpaRepository<Source, String> {

    List<Source> findAllByEnabledTrue();

    List<Source> findAllByCodeInAndEnabledTrue(Collection<String> codes);

    boolean existsByCode(String code);
}
