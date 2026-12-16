package net.misbah.creditservice.dto;

import java.time.Instant;

public record LinkCodeView(String code, Instant expiresAt) {
}
