package tn.essat.projectflow.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.essat.projectflow.dto.notification.NotificationResponse;
import tn.essat.projectflow.entity.Notification;
import tn.essat.projectflow.exception.ResourceNotFoundException;
import tn.essat.projectflow.mapper.NotificationMapper;
import tn.essat.projectflow.repository.NotificationRepository;
import tn.essat.projectflow.security.CurrentUserService;

/** Consultation des notifications de l'utilisateur connecté (l'envoi passe par NotificationPublisher). */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final CurrentUserService currentUserService;
    private final NotificationMapper notificationMapper;

    public NotificationService(NotificationRepository notificationRepository, CurrentUserService currentUserService,
                               NotificationMapper notificationMapper) {
        this.notificationRepository = notificationRepository;
        this.currentUserService = currentUserService;
        this.notificationMapper = notificationMapper;
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listMine() {
        return notificationRepository
                .findTop50ByRecipientIdOrderByCreatedAtDescIdDesc(currentUserService.getCurrentUserId())
                .stream().map(notificationMapper::toResponse).toList();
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
        return notificationMapper.toResponse(notification);
    }

    @Transactional
    public void markAllAsRead() {
        notificationRepository.findByRecipientIdAndReadFalse(currentUserService.getCurrentUserId())
                .forEach(Notification::markAsRead);
    }
}
