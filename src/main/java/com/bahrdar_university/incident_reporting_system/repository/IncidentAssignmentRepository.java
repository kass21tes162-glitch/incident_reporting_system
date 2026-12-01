package com.bahrdar_university.incident_reporting_system.repository;

import com.bahrdar_university.incident_reporting_system.entity.IncidentAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentAssignmentRepository extends JpaRepository<IncidentAssignment, Long> {

    List<IncidentAssignment> findByIncidentIdOrderByAssignedAtDescIdDesc(Long incidentId);
}
