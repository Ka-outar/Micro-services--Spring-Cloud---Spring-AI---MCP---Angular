package net.misbah.creditservice.controllers;

import net.misbah.creditservice.dto.LinkCodeView;
import net.misbah.creditservice.dto.LinkRequestDto;
import net.misbah.creditservice.dto.LinkStatusView;
import net.misbah.creditservice.entities.TelegramLink;
import net.misbah.creditservice.security.BotKeyValidator;
import net.misbah.creditservice.security.CurrentUser;
import net.misbah.creditservice.service.TelegramLinkService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class TelegramLinkController {
    private final TelegramLinkService linkService;
    private final BotKeyValidator botKeyValidator;

    public TelegramLinkController(TelegramLinkService linkService, BotKeyValidator botKeyValidator) {
        this.linkService = linkService;
        this.botKeyValidator = botKeyValidator;
    }

    // ---- Appels depuis Angular (client authentifie) ----

    @PostMapping("/api/telegram/link-code")
    public LinkCodeView generateCode(@AuthenticationPrincipal Jwt jwt) {
        return linkService.generateCode(CurrentUser.from(jwt));
    }

    @GetMapping("/api/telegram/status")
    public LinkStatusView status(@AuthenticationPrincipal Jwt jwt) {
        return linkService.status(jwt.getSubject());
    }

    @DeleteMapping("/api/telegram/link")
    public ResponseEntity<Void> unlink(@AuthenticationPrincipal Jwt jwt) {
        linkService.unlink(jwt.getSubject());
        return ResponseEntity.noContent().build();
    }

    // ---- Appel depuis le bot Telegram (cle technique) ----

    @PostMapping("/api/internal/telegram/link")
    public Map<String, Object> redeem(@RequestHeader(value = "X-Bot-Key", required = false) String botKey,
                                      @RequestBody LinkRequestDto dto) {
        botKeyValidator.check(botKey);
        TelegramLink link = linkService.redeem(dto.code(), dto.chatId());
        return Map.of("linked", true, "customerName", String.valueOf(link.getCustomerName()));
    }
}
