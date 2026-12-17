package ma.enset.notificationservice.repository;

import ma.enset.notificationservice.entities.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, String> {
    List<Notification> findByClientIdOrderByCreatedAtDesc(String clientId);
}
