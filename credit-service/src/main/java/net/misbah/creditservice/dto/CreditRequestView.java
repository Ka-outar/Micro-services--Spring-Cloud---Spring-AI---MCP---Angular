package net.misbah.creditservice.dto;

import net.misbah.creditservice.entities.CreditRequest;

import java.math.BigDecimal;
import java.time.Instant;

public record CreditRequestView(
        String reference,
        String customerId,
        String customerName,
        BigDecimal amount,
        int durationMonths,
        String status,
        String channel,
        Instant createdAt,
        Instant decidedAt,
        String decisionReason,
        String decidedBy) {

    public static CreditRequestView from(CreditRequest c) {
        return new CreditRequestView(c.getReference(), c.getCustomerId(), c.getCustomerName(),
                c.getAmount(), c.getDurationMonths(), c.getStatus().name(), c.getChannel().name(),
                c.getCreatedAt(), c.getDecidedAt(), c.getDecisionReason(), c.getDecidedBy());
    }
}
