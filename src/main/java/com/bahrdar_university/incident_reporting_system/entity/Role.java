package com.bahrdar_university.incident_reporting_system.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public enum Role {
    STUDENT("Student"),
    OFFICER("Security Officer"),
    ADMIN("Administrator");
    private final String label;//to derope dowen in the front end in role box
}
