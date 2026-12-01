
package com.bahrdar_university.incident_reporting_system.repository;

import com.bahrdar_university.incident_reporting_system.entity.IncidentUpdate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentUpdateRepository extends JpaRepository<IncidentUpdate, Long> {

    List<IncidentUpdate> findByIncidentIdOrderByCreatedAtAscIdAsc(Long incidentId);

    List<IncidentUpdate> findByIncidentIdAndVisibleToReporterTrueOrderByCreatedAtAscIdAsc(Long incidentId);
}
