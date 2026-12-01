package com.bahrdar_university.incident_reporting_system.service.impl;

import com.bahrdar_university.incident_reporting_system.dto.IncidentDtos.Summary;
import com.bahrdar_university.incident_reporting_system.entity.Incident;
import com.bahrdar_university.incident_reporting_system.entity.Role;
import org.springframework.stereotype.Component;

/** Maps entities to DTOs. Must be called inside a transaction (lazy associations). */
@Component
public class IncidentMapper {

    public Summary toSummary(Incident i, Role viewerRole) {
        boolean student = viewerRole == Role.STUDENT;
        return new Summary(
                i.getId(),
                i.getReference(),
                i.getCategory().getName(),
                i.getLocation(),
                i.getIncidentDatetime(),
                student ? null : i.getPriority().name(),
                student ? null : i.getPriority().getLabel(),
                i.getStatus().name(),
                i.getStatus().getLabel(),
                student ? null : i.getReporter().getFullName(),
                student || i.getAssignedOfficer() == null ? null : i.getAssignedOfficer().getFullName(),
                i.getCreatedAt(),
                i.getUpdatedAt());
    }
}
