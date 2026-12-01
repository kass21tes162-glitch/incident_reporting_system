package com.bahrdar_university.incident_reporting_system.service.interfaces;

import com.bahrdar_university.incident_reporting_system.dto.NotificationDtos.NotificationDto;
import com.bahrdar_university.incident_reporting_system.dto.NotificationDtos.UnreadCount;
import com.bahrdar_university.incident_reporting_system.dto.PageResponse;
import com.bahrdar_university.incident_reporting_system.entity.Incident;
import com.bahrdar_university.incident_reporting_system.entity.User;

public interface INotificationService {
    void notifyUser(User user, Incident incident, String message);
    void notifyAdmins(Incident incident, Long excludeUserId, String message);
    PageResponse<NotificationDto> list(Long userId, boolean unreadOnly, int page, int size);
    UnreadCount unreadCount(Long userId);
    NotificationDto markRead(Long userId, Long notificationId);
    int markAllRead(Long userId);
}
