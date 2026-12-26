package tn.essat.projectflow.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.essat.projectflow.dto.notification.NotificationResponse;
import tn.essat.projectflow.entity.Notification;
import tn.essat.projectflow.exception.ResourceNotFoundException;
import tn.essat.projectflow.repository.NotificationRepository;
import tn.essat.projectflow.security.CurrentUserService;

/** Consultation des notifications de l'utilisateur connecté. */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final CurrentUserService currentUserService;

    public NotificationService(NotificationRepository notificationRepository, CurrentUserService currentUserService) {
        this.notificationRepository = notificationRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listMine() {
        return notificationRepository
                .findTop50ByRecipientIdOrderByCreatedAtDescIdDesc(currentUserService.getCurrentUserId())
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public long countUnread() {
        return notificationRepository.countByRecipientIdAndReadFalse(currentUserService.getCurrentUserId());
    }

    @Transactional
    public NotificationResponse markAsRead(Long id) {
        Notification notification = notificationRepository
                .findByIdAndRecipientId(id, currentUserService.getCurrentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Notification", id));
        notification.markAsRead();
        return toResponse(notification);
    }

    @Transactional
    public void markAllAsRead() {
        notificationRepository.findByRecipientIdAndReadFalse(currentUserService.getCurrentUserId())
                .forEach(Notification::markAsRead);
    }

    private NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(notification.getId(), notification.getType(), notification.getMessage(),
                notification.getTaskId(), notification.isRead(), notification.getCreatedAt());
    }
}
