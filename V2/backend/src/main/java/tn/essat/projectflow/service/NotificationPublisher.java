package tn.essat.projectflow.service;

import tn.essat.projectflow.entity.NotificationType;
import tn.essat.projectflow.entity.User;

/**
 * Abstraction d'envoi de notification. Les services métier en dépendent au lieu d'utiliser
 * directement le repository : on pourra ajouter un envoi par e-mail ou WebSocket sans les modifier (DIP).
 */
public interface NotificationPublisher {

    void publish(User recipient, NotificationType type, String message, Long taskId);
}
