package net.misbah.creditservice.controllers;

import net.misbah.creditservice.dto.CreateCreditRequestDto;
import net.misbah.creditservice.dto.CreditRequestView;
import net.misbah.creditservice.entities.CreditRequest;
import net.misbah.creditservice.enums.CreditStatus;
import net.misbah.creditservice.enums.DepositChannel;
import net.misbah.creditservice.security.CurrentUser;
import net.misbah.creditservice.service.CreditRequestService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/credits")
public class CreditRequestController {
    private final CreditRequestService service;

    public CreditRequestController(CreditRequestService service) {
        this.service = service;
    }

    /** Depot depuis Angular : le client est celui du token, pas celui du corps de la requete. */
    @PostMapping
    public ResponseEntity<CreditRequestView> create(@AuthenticationPrincipal Jwt jwt,
                                                    @RequestBody CreateCreditRequestDto dto) {
        CurrentUser user = CurrentUser.from(jwt);
        CreditRequest created = service.create(user.id(), user.displayName(),
                dto.amount(), dto.durationMonths(), DepositChannel.ANGULAR);
        return ResponseEntity.status(HttpStatus.CREATED).body(CreditRequestView.from(created));
    }

    /** Espace client : uniquement ses propres demandes (Angular et Telegram). */
    @GetMapping("/mine")
    public List<CreditRequestView> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.findByCustomer(jwt.getSubject()).stream().map(CreditRequestView::from).toList();
    }

    /** Detail : proprietaire ou conseiller, sinon 403. */
    @GetMapping("/{reference}")
    public CreditRequestView get(@AuthenticationPrincipal Jwt jwt, @PathVariable String reference) {
        CurrentUser user = CurrentUser.from(jwt);
        return CreditRequestView.from(service.findForUser(reference, user.id(), user.advisor()));
    }

    /** Liste conseiller avec filtres optionnels (statut, periode de depot). */
    @GetMapping
    public List<CreditRequestView> search(
            @RequestParam(required = false) CreditStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.search(status, from, to).stream().map(CreditRequestView::from).toList();
    }
}
