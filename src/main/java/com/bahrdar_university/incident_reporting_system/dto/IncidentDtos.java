package com.bahrdar_university.incident_reporting_system.dto;

import com.bahrdar_university.incident_reporting_system.entity.IncidentStatus;
import com.bahrdar_university.incident_reporting_system.entity.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
@NoArgsConstructor
public final class IncidentDtos {
    public record CreateRequest(
            @NotNull(message = "Category is required") Long categoryId,
            @NotBlank(message = "Location is required") @Size(min = 3, max = 200, message = "Location must be 3-200 characters") String location,
            @NotNull(message = "Date and time of the incident is required")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime incidentDatetime,
            @NotBlank(message = "Description is required") @Size(min = 10, max = 5000, message = "Description must be 10-5000 characters") String description) {
    }

    public record StatusChangeRequest(
            @NotNull(message = "Status is required") IncidentStatus status,
            @Size(max = 2000, message = "Note must be at most 2000 characters") String note,
            Boolean visibleToReporter) {
    }

    public record AssignRequest(
            @NotNull(message = "Select a security officer") Long officerId,
            @Size(max = 500, message = "Note must be at most 500 characters") String note) {
    }

    public record PriorityRequest(@NotNull(message = "Priority is required") Priority priority) {
    }

    public record CategoryChangeRequest(@NotNull(message = "Category is required") Long categoryId) {
    }

    public record NoteRequest(
            @NotBlank(message = "Note is required") @Size(max = 2000, message = "Note must be at most 2000 characters") String note,
            Boolean visibleToReporter) {
    }
    public record Filter(IncidentStatus status, Priority priority, Long categoryId, String q,
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                         Long officerId, Boolean unassigned, String sort) {
    }

    public record CategoryRef(Long id, String name) {
    }

    public record Person(Long id, String fullName, String email, String phone) {
    }

    public record Summary(Long id, String reference, String categoryName, String location,
                          LocalDateTime incidentDatetime, String priority, String priorityLabel,
                          String status, String statusLabel, String reporterName, String assignedOfficerName,
                          LocalDateTime createdAt, LocalDateTime updatedAt) {
    }

    public record ImageDto(Long id, String originalFileName, String contentType, long sizeBytes, String url) {
    }

    public record UpdateDto(Long id, String updateType, String status, String statusLabel, String note,
                            boolean visibleToReporter, String authorName, String authorRole,
                            LocalDateTime createdAt) {
    }

    public record AssignmentDto(Long id, String officerName, String assignedByName, String note,
                                LocalDateTime assignedAt) {
    }

    public record StatusOption(String status, String label) {
    }

    public record Actions(List<StatusOption> statusTransitions, boolean canAssign, boolean canAddNote,
                          boolean canChangePriority, boolean canChangeCategory) {
    }

    public record Detail(Long id, String reference, CategoryRef category, String location,
                         LocalDateTime incidentDatetime, String description, String priority, String priorityLabel,
                         String status, String statusLabel, LocalDateTime createdAt, LocalDateTime updatedAt,
                         LocalDateTime closedAt, Person reporter, Person assignedOfficer, boolean assigned,
                         List<ImageDto> images, List<UpdateDto> updates, List<AssignmentDto> assignments,
                         Actions actions) {
    }
}
