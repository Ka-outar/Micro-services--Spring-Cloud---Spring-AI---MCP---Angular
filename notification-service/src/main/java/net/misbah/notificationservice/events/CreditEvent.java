package net.misbah.notificationservice.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;

/** Copie cote consommateur du contrat d'evenement publie par credit-service. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CreditEvent(
        String eventId,
        String type,
        String reference,
        String customerId,
        String customerName,
        BigDecimal amount,
        int durationMonths,
        String status,
        String channel,
        String decisionReason,
        String decidedBy,
        Instant occurredAt) {

    public static final String DECIDED = "CREDIT_REQUEST_DECIDED";
}
