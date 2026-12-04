package com.bahrdar_university.incident_reporting_system.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "incident_images")
public class IncidentImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "image_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)//አላስፈላጊ የዳታቤዝ ጥያቄዎችን በመቀነስ የሲስተሙን ፍጥነት እና አፈጻጸም ይጨምራል
    @JoinColumn(name = "incident_id", nullable = false, updatable = false)
    private Incident incident;

    @Column(name = "stored_file_name", nullable = false, unique = true, length = 100)
    private String storedFileName;

    @Column(name = "original_file_name", nullable = false, length = 150)
    private String originalFileName;

    @Column(name = "content_type", nullable = false, length = 50)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private LocalDateTime uploadedAt;
    @PrePersist
    void onCreate() {
        uploadedAt = LocalDateTime.now();
    }

    /** Convenience constructor — id and uploadedAt are auto-set by JPA. */
    public IncidentImage(Incident incident, String storedFileName, String originalFileName,
                         String contentType, long sizeBytes) {
        this.incident = incident;
        this.storedFileName = storedFileName;
        this.originalFileName = originalFileName;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
    }
}
