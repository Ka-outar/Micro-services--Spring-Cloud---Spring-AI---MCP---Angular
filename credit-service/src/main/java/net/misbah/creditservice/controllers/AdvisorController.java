package net.misbah.creditservice.controllers;

import net.misbah.creditservice.dto.CreditRequestView;
import net.misbah.creditservice.dto.DashboardView;
import net.misbah.creditservice.dto.DecisionDto;
import net.misbah.creditservice.security.CurrentUser;
import net.misbah.creditservice.service.CreditRequestService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/** Operations reservees au conseiller (role verifie par SecurityConfig). */
@RestController
@RequestMapping("/api/credits")
public class AdvisorController {
    private final CreditRequestService service;

    public AdvisorController(CreditRequestService service) {
        this.service = service;
    }

    @PostMapping("/{reference}/accept")
    public CreditRequestView accept(@AuthenticationPrincipal Jwt jwt, @PathVariable String reference,
                                    @RequestBody DecisionDto dto) {
        return CreditRequestView.from(service.decide(reference, true, dto.reason(), CurrentUser.from(jwt).displayName()));
    }

    @PostMapping("/{reference}/refuse")
    public CreditRequestView refuse(@AuthenticationPrincipal Jwt jwt, @PathVariable String reference,
                                    @RequestBody DecisionDto dto) {
        return CreditRequestView.from(service.decide(reference, false, dto.reason(), CurrentUser.from(jwt).displayName()));
    }

    /** Nombre de demandes en attente / acceptees / refusees et delai moyen de decision. */
    @GetMapping("/dashboard")
    public DashboardView dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.dashboard(from, to);
    }

    /** Republie l'evenement de decision (meme identifiant) pour tester l'idempotence des notifications. */
    @PostMapping("/{reference}/replay-decision")
    public CreditRequestView replay(@PathVariable String reference) {
        return CreditRequestView.from(service.replayDecision(reference));
    }
}
