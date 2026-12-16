package net.misbah.creditservice.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import net.misbah.creditservice.enums.CreditStatus;
import net.misbah.creditservice.enums.DepositChannel;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "credit_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private String reference;

    /** Identifiant Keycloak (claim "sub") du client : identite verifiee. */
    @Column(nullable = false)
    private String customerId;
    private String customerName;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false)
    private int durationMonths;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CreditStatus status;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DepositChannel channel;

    @Column(nullable = false)
    private Instant createdAt;
    private Instant decidedAt;
    @Column(length = 1000)
    private String decisionReason;
    private String decidedBy;

    /** Identifiants uniques des evenements Kafka (rejeu = meme identifiant). */
    private String createdEventId;
    private String decisionEventId;
}
