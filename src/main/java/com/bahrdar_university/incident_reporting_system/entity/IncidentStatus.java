package com.bahrdar_university.incident_reporting_system.entity;

import lombok.AllArgsConstructor;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Stream;

@AllArgsConstructor
public enum IncidentStatus {
    SUBMITTED("Submitted"),
    UNDER_REVIEW("Under Review"),
    ASSIGNED("Assigned"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved"),
    CLOSED("Closed");

    /** Statuses in which an incident still needs work or a decision. */
    public static final Set<IncidentStatus> OPEN =
            EnumSet.of(SUBMITTED, UNDER_REVIEW, ASSIGNED, IN_PROGRESS);

    private final String label;

    public String getLabel() {
        return label;
    }

    /** Returns a sequential stream of this set's elements — used by dashboard totals. */
    public static Stream<IncidentStatus> stream() {
        return Stream.of(values());
    }
}
