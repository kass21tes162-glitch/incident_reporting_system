package com.bahrdar_university.incident_reporting_system.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
@Entity
@Table(name = "incident_assignments")
public class IncidentAssignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "assignment_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "incident_id", nullable = false, updatable = false)
    private Incident incident;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "officer_id", nullable = false, updatable = false)
    private User officer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assigned_by", nullable = false, updatable = false)
    private User assignedBy;

    @Column(length = 500)
    private String note;

    @Column(name = "assigned_at", nullable = false, updatable = false)
    private LocalDateTime assignedAt;
    @PrePersist
    void onCreate() {
        assignedAt = LocalDateTime.now();
    }

    /** Convenience constructor — id and assignedAt are auto-set by JPA. */
    public IncidentAssignment(Incident incident, User officer, User assignedBy, String note) {
        this.incident = incident;
        this.officer = officer;
        this.assignedBy = assignedBy;
        this.note = note;
    }
}
