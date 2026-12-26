package tn.essat.projectflow.mapper;

import org.springframework.stereotype.Component;
import tn.essat.projectflow.dto.notification.NotificationResponse;
import tn.essat.projectflow.entity.Notification;

/** Conversion des notifications en DTO. */
@Component
public class NotificationMapper {

    public NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(notification.getId(), notification.getType(), notification.getMessage(),
                notification.getTaskId(), notification.isRead(), notification.getCreatedAt());
    }
}
