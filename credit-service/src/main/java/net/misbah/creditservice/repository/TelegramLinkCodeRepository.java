package net.misbah.creditservice.repository;

import net.misbah.creditservice.entities.TelegramLinkCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface TelegramLinkCodeRepository extends JpaRepository<TelegramLinkCode, String> {
    void deleteByExpiresAtBefore(Instant instant);

    void deleteByCustomerId(String customerId);
}
