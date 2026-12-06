package com.abhay.lms.service;

import com.abhay.lms.entity.learning.NotificationEntity;
import com.abhay.lms.entity.learning.NotificationType;
import com.abhay.lms.exception.ResourceNotFoundException;
import com.abhay.lms.repository.NotificationRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public NotificationEntity notify(
            Long recipientUserId,
            String title,
            String message,
            NotificationType type,
            String referenceType,
            Long referenceId,
            String actionUrl
    ) {
        if (recipientUserId == null) return null;
        NotificationEntity entity = NotificationEntity.builder()
                .recipientUserId(recipientUserId)
                .title(title)
                .message(message)
                .type(type)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .actionUrl(actionUrl)
                .isRead(false)
                .build();
        return notificationRepository.save(entity);
    }

    public List<NotificationEntity> getUserNotifications(Long userId) {
        return notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(userId);
    }

    public long getUnreadCount(Long userId) {
        return notificationRepository.countByRecipientUserIdAndIsReadFalse(userId);
    }

    @Transactional
    public NotificationEntity markRead(Long notificationId, Long userId) {
        NotificationEntity n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!n.getRecipientUserId().equals(userId)) {
            throw new AccessDeniedException("You cannot modify another user's notification.");
        }
        n.setIsRead(true);
        return notificationRepository.save(n);
    }

    @Transactional
    public void markAllRead(Long userId) {
        List<NotificationEntity> list = notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(userId);
        for (NotificationEntity n : list) {
            if (!Boolean.TRUE.equals(n.getIsRead())) {
                n.setIsRead(true);
            }
        }
        notificationRepository.saveAll(list);
    }

    @Transactional
    public void deleteNotification(Long notificationId, Long userId) {
        NotificationEntity n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!n.getRecipientUserId().equals(userId)) {
            throw new AccessDeniedException("You cannot delete another user's notification.");
        }
        notificationRepository.delete(n);
    }
}
