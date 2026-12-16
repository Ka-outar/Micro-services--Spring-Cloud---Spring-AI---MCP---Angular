package net.misbah.creditservice.security;

import net.misbah.creditservice.exceptions.ForbiddenOperationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Verifie la cle technique partagee avec le bot Telegram (comparaison a temps constant). */
@Component
public class BotKeyValidator {
    private final byte[] expected;

    public BotKeyValidator(@Value("${ebank.bot.api-key}") String apiKey) {
        this.expected = apiKey.getBytes(StandardCharsets.UTF_8);
    }

    public void check(String provided) {
        if (provided == null || !MessageDigest.isEqual(expected, provided.getBytes(StandardCharsets.UTF_8))) {
            throw new ForbiddenOperationException("Cle technique du bot invalide.");
        }
    }
}
