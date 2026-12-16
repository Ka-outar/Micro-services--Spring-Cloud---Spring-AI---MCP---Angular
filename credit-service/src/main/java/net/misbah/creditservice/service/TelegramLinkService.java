package net.misbah.creditservice.service;

import net.misbah.creditservice.dto.LinkCodeView;
import net.misbah.creditservice.dto.LinkStatusView;
import net.misbah.creditservice.entities.TelegramLink;
import net.misbah.creditservice.entities.TelegramLinkCode;
import net.misbah.creditservice.exceptions.InvalidCreditRequestException;
import net.misbah.creditservice.repository.TelegramLinkCodeRepository;
import net.misbah.creditservice.repository.TelegramLinkRepository;
import net.misbah.creditservice.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Association d'un compte Telegram a l'identite E-Bank.
 * 1) Le client, connecte dans Angular (token Keycloak), genere un code a usage unique.
 * 2) Il envoie "/link CODE" au bot Telegram : le bot echange le code contre l'association chatId -> client.
 */
@Service
public class TelegramLinkService {
    private static final Duration CODE_VALIDITY = Duration.ofMinutes(10);

    private final SecureRandom random = new SecureRandom();
    private final TelegramLinkRepository linkRepository;
    private final TelegramLinkCodeRepository codeRepository;

    public TelegramLinkService(TelegramLinkRepository linkRepository, TelegramLinkCodeRepository codeRepository) {
        this.linkRepository = linkRepository;
        this.codeRepository = codeRepository;
    }

    @Transactional
    public LinkCodeView generateCode(CurrentUser user) {
        codeRepository.deleteByExpiresAtBefore(Instant.now());
        codeRepository.deleteByCustomerId(user.id());
        String code;
        do {
            code = String.format("%06d", random.nextInt(1_000_000));
        } while (codeRepository.existsById(code));
        TelegramLinkCode entity = new TelegramLinkCode(code, user.id(), user.displayName(),
                Instant.now().plus(CODE_VALIDITY));
        codeRepository.save(entity);
        return new LinkCodeView(entity.getCode(), entity.getExpiresAt());
    }

    @Transactional
    public TelegramLink redeem(String code, Long chatId) {
        if (code == null || chatId == null) {
            throw new InvalidCreditRequestException("Code ou chat Telegram manquant.");
        }
        TelegramLinkCode entity = codeRepository.findById(code.trim())
                .orElseThrow(() -> new InvalidCreditRequestException("Code invalide ou expire."));
        if (entity.getExpiresAt().isBefore(Instant.now())) {
            codeRepository.delete(entity);
            throw new InvalidCreditRequestException("Code invalide ou expire.");
        }
        // un client = un seul compte Telegram
        Optional<TelegramLink> existing = linkRepository.findByCustomerId(entity.getCustomerId());
        if (existing.isPresent() && !existing.get().getChatId().equals(chatId)) {
            linkRepository.delete(existing.get());
            linkRepository.flush();
        }
        TelegramLink link = linkRepository.save(
                new TelegramLink(chatId, entity.getCustomerId(), entity.getCustomerName(), Instant.now()));
        codeRepository.delete(entity); // usage unique
        return link;
    }

    @Transactional(readOnly = true)
    public Optional<TelegramLink> findByChatId(Long chatId) {
        return chatId == null ? Optional.empty() : linkRepository.findById(chatId);
    }

    @Transactional(readOnly = true)
    public LinkStatusView status(String customerId) {
        return linkRepository.findByCustomerId(customerId)
                .map(l -> new LinkStatusView(true, l.getChatId(), l.getLinkedAt()))
                .orElse(new LinkStatusView(false, null, null));
    }

    @Transactional
    public void unlink(String customerId) {
        linkRepository.findByCustomerId(customerId).ifPresent(linkRepository::delete);
    }
}
