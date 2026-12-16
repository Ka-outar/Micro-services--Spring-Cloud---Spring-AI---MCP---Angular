package net.misbah.notificationservice.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant unique de l'evenement Kafka : la contrainte d'unicite garantit l'idempotence. */
    @Column(nullable = false, unique = true, updatable = false)
    private String eventId;

    @Column(nullable = false)
    private String customerId;
    @Column(nullable = false)
    private String reference;
    private String status;
    @Column(length = 1000)
    private String message;
    @Column(nullable = false)
    private Instant createdAt;
    private boolean seen;
}
