package net.misbah.creditservice.dto;

import java.math.BigDecimal;

public record CreateCreditRequestDto(BigDecimal amount, Integer durationMonths) {
}
