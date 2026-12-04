package com.bahrdar_university.incident_reporting_system.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Stream;
@Getter
@AllArgsConstructor
public enum IncidentStatus {
    SUBMITTED("Submitted"),
    UNDER_REVIEW("Under Review"),
    ASSIGNED("Assigned"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved"),
    CLOSED("Closed");
    public static final Set<IncidentStatus> OPEN =
            EnumSet.of(SUBMITTED, UNDER_REVIEW, ASSIGNED, IN_PROGRESS);
    private final String label;
    public static Stream<IncidentStatus> stream() {
        return Stream.of(values());
    }
}
