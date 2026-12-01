package com.bahrdar_university.incident_reporting_system.repository;

import com.bahrdar_university.incident_reporting_system.entity.IncidentImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IncidentImageRepository extends JpaRepository<IncidentImage, Long> {

    List<IncidentImage> findByIncidentIdOrderByIdAsc(Long incidentId);

    Optional<IncidentImage> findByIdAndIncidentId(Long id, Long incidentId);
}
