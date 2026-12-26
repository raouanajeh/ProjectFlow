package tn.essat.projectflow.service.impl;

import org.springframework.stereotype.Component;
import tn.essat.projectflow.common.TextUtils;
import tn.essat.projectflow.entity.Notification;
import tn.essat.projectflow.entity.NotificationType;
import tn.essat.projectflow.entity.User;
import tn.essat.projectflow.repository.NotificationRepository;
import tn.essat.projectflow.service.NotificationPublisher;

/** Implémentation qui enregistre les notifications en base (affichées dans l'application). */
@Component
public class DatabaseNotificationPublisher implements NotificationPublisher {

    private final NotificationRepository notificationRepository;

    public DatabaseNotificationPublisher(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public void publish(User recipient, NotificationType type, String message, Long taskId) {
        Notification notification = new Notification();
        notification.setRecipient(recipient);
        notification.setType(type);
        notification.setMessage(TextUtils.abbreviate(message, Notification.MESSAGE_MAX_LENGTH));
        notification.setTaskId(taskId);
        notificationRepository.save(notification);
    }
}
