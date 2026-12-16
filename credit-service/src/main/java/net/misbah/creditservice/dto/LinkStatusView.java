package net.misbah.creditservice.dto;

import java.time.Instant;

public record LinkStatusView(boolean linked, Long chatId, Instant linkedAt) {
}
