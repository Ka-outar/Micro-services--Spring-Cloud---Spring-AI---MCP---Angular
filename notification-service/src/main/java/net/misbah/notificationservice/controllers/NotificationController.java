package net.misbah.notificationservice.controllers;

import net.misbah.notificationservice.entities.Notification;
import net.misbah.notificationservice.repository.NotificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Le client ne consulte que ses propres notifications (identite = sub du token). */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationRepository repository;

    public NotificationController(NotificationRepository repository) {
        this.repository = repository;
    }

    public record NotificationView(Long id, String reference, String status, String message,
                                   Instant createdAt, boolean seen) {
        static NotificationView from(Notification n) {
            return new NotificationView(n.getId(), n.getReference(), n.getStatus(), n.getMessage(),
                    n.getCreatedAt(), n.isSeen());
        }
    }

    @GetMapping("/mine")
    public List<NotificationView> mine(@AuthenticationPrincipal Jwt jwt) {
        return repository.findByCustomerIdOrderByCreatedAtDesc(jwt.getSubject())
                .stream().map(NotificationView::from).toList();
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("unread", repository.countByCustomerIdAndSeenFalse(jwt.getSubject()));
    }

    @PostMapping("/{id}/read")
    public NotificationView markAsRead(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        Notification notification = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification introuvable"));
        if (!notification.getCustomerId().equals(jwt.getSubject())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette notification ne vous appartient pas");
        }
        notification.setSeen(true);
        return NotificationView.from(repository.save(notification));
    }
}
