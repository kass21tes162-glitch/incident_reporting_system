package com.bahrdar_university.incident_reporting_system.dto;

import com.bahrdar_university.incident_reporting_system.entity.Notification;

import java.time.LocalDateTime;

public final class NotificationDtos {

    private NotificationDtos() {
    }

    public record NotificationDto(Long id, String message, boolean read, LocalDateTime createdAt, Long incidentId) {
        public static NotificationDto from(Notification n) {
            Long incidentId = n.getIncident() == null ? null : n.getIncident().getId();
            return new NotificationDto(n.getId(), n.getMessage(), n.isReadFlag(), n.getCreatedAt(), incidentId);
        }
    }

    public record UnreadCount(long unread) {
    }
}
