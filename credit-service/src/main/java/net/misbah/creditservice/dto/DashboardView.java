package net.misbah.creditservice.dto;

import java.time.LocalDate;
import java.util.Map;

public record DashboardView(
        long total,
        long pending,
        long accepted,
        long refused,
        Double averageDecisionSeconds,
        String averageDecisionHuman,
        Map<String, Long> byChannel,
        LocalDate from,
        LocalDate to) {
}
