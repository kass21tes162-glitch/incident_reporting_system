package com.bahrdar_university.incident_reporting_system.service.impl;

import com.bahrdar_university.incident_reporting_system.dto.NotificationDtos.NotificationDto;
import com.bahrdar_university.incident_reporting_system.dto.NotificationDtos.UnreadCount;
import com.bahrdar_university.incident_reporting_system.dto.PageResponse;
import com.bahrdar_university.incident_reporting_system.entity.*;
import com.bahrdar_university.incident_reporting_system.entity.AccountStatus;
import com.bahrdar_university.incident_reporting_system.entity.Role;
import com.bahrdar_university.incident_reporting_system.entity.Incident;
import com.bahrdar_university.incident_reporting_system.entity.Notification;
import com.bahrdar_university.incident_reporting_system.exception.ApiException;
import com.bahrdar_university.incident_reporting_system.repository.NotificationRepository;
import com.bahrdar_university.incident_reporting_system.repository.UserRepository;
import com.bahrdar_university.incident_reporting_system.service.interfaces.INotificationService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService implements INotificationService {

    private final NotificationRepository notifications;
    private final UserRepository users;

    public NotificationService(NotificationRepository notifications, UserRepository users) {
        this.notifications = notifications;
        this.users = users;
    }

    /** Creates an in-app notification inside the caller's transaction. */
    public void notifyUser(User user, Incident incident, String message) {
        if (user == null) {
            return;
        }
        String text = message.length() > 500 ? message.substring(0, 497) + "..." : message;
        notifications.save(new Notification(user, incident, text));
    }

    /** Notifies every active administrator except the person who caused the event. */
    public void notifyAdmins(Incident incident, Long excludeUserId, String message) {
        for (User admin : users.findByRoleAndAccountStatus(Role.ADMIN, AccountStatus.ACTIVE)) {
            if (!admin.getId().equals(excludeUserId)) {
                notifyUser(admin, incident, message);
            }
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationDto> list(Long userId, boolean unreadOnly, int page, int size) {
        PageRequest pr = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        var result = unreadOnly
                ? notifications.findByUserIdAndReadFlagFalseOrderByCreatedAtDescIdDesc(userId, pr)
                : notifications.findByUserIdOrderByCreatedAtDescIdDesc(userId, pr);
        return PageResponse.of(result, NotificationDto::from);
    }

    @Transactional(readOnly = true)
    public UnreadCount unreadCount(Long userId) {
        return new UnreadCount(notifications.countByUserIdAndReadFlagFalse(userId));
    }

    @Transactional
    public NotificationDto markRead(Long userId, Long notificationId) {
        Notification n = notifications.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> ApiException.notFound("Notification not found."));
        n.setReadFlag(true);
        return NotificationDto.from(notifications.save(n));
    }

    @Transactional
    public int markAllRead(Long userId) {
        return notifications.markAllRead(userId);
    }
}