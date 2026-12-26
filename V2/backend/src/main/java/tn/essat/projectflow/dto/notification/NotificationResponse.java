package tn.essat.projectflow.dto.notification;

import java.time.LocalDateTime;
import tn.essat.projectflow.entity.NotificationType;

public record NotificationResponse(
        Long id,
        NotificationType type,
        String message,
        Long taskId,
        boolean read,
        LocalDateTime createdAt) {
}
