package net.misbah.notificationservice.repository;

import net.misbah.notificationservice.entities.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    boolean existsByEventId(String eventId);

    List<Notification> findByCustomerIdOrderByCreatedAtDesc(String customerId);

    long countByCustomerIdAndSeenFalse(String customerId);
}
