package net.misbah.creditservice.events;

import net.misbah.creditservice.entities.CreditRequest;

import java.math.BigDecimal;
import java.time.Instant;

/** Evenement Kafka de credit (creation ou decision). eventId unique, rejoue a l'identique. */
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

    public static final String CREATED = "CREDIT_REQUEST_CREATED";
    public static final String DECIDED = "CREDIT_REQUEST_DECIDED";

    public static CreditEvent created(CreditRequest c) {
        return new CreditEvent(c.getCreatedEventId(), CREATED, c.getReference(), c.getCustomerId(),
                c.getCustomerName(), c.getAmount(), c.getDurationMonths(), c.getStatus().name(),
                c.getChannel().name(), null, null, c.getCreatedAt());
    }

    public static CreditEvent decided(CreditRequest c) {
        return new CreditEvent(c.getDecisionEventId(), DECIDED, c.getReference(), c.getCustomerId(),
                c.getCustomerName(), c.getAmount(), c.getDurationMonths(), c.getStatus().name(),
                c.getChannel().name(), c.getDecisionReason(), c.getDecidedBy(), c.getDecidedAt());
    }
}
