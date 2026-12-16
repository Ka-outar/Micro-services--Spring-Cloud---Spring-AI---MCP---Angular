package net.misbah.creditservice.service;

import net.misbah.creditservice.dto.DashboardView;
import net.misbah.creditservice.entities.CreditRequest;
import net.misbah.creditservice.enums.CreditStatus;
import net.misbah.creditservice.enums.DepositChannel;
import net.misbah.creditservice.events.CreditEvent;
import net.misbah.creditservice.exceptions.AlreadyDecidedException;
import net.misbah.creditservice.exceptions.CreditRequestNotFoundException;
import net.misbah.creditservice.exceptions.ForbiddenOperationException;
import net.misbah.creditservice.exceptions.InvalidCreditRequestException;
import net.misbah.creditservice.repository.CreditRequestRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Logique metier commune aux deux canaux de depot (Angular et Telegram) :
 * validation, rattachement a l'identite verifiee, decision et evenements.
 */
@Service
public class CreditRequestService {
    public static final BigDecimal MIN_AMOUNT = new BigDecimal("1000");
    public static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000");
    public static final int MIN_MONTHS = 6;
    public static final int MAX_MONTHS = 360;

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final Instant FAR_FUTURE = Instant.parse("2100-01-01T00:00:00Z");

    private final SecureRandom random = new SecureRandom();
    private final CreditRequestRepository repository;
    private final ApplicationEventPublisher eventPublisher;

    public CreditRequestService(CreditRequestRepository repository, ApplicationEventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    /** Regles de validation (les memes pour Angular et Telegram). */
    public void validate(BigDecimal amount, Integer durationMonths) {
        if (amount == null || durationMonths == null) {
            throw new InvalidCreditRequestException("Le montant et la duree sont obligatoires.");
        }
        if (amount.compareTo(MIN_AMOUNT) < 0 || amount.compareTo(MAX_AMOUNT) > 0) {
            throw new InvalidCreditRequestException(
                    "Le montant doit etre compris entre " + MIN_AMOUNT.toPlainString()
                            + " et " + MAX_AMOUNT.toPlainString() + " MAD.");
        }
        if (durationMonths < MIN_MONTHS || durationMonths > MAX_MONTHS) {
            throw new InvalidCreditRequestException(
                    "La duree doit etre comprise entre " + MIN_MONTHS + " et " + MAX_MONTHS + " mois.");
        }
    }

    @Transactional
    public CreditRequest create(String customerId, String customerName, BigDecimal amount,
                                Integer durationMonths, DepositChannel channel) {
        validate(amount, durationMonths);
        CreditRequest request = CreditRequest.builder()
                .reference(newReference())
                .customerId(customerId)
                .customerName(customerName)
                .amount(amount.setScale(2, RoundingMode.HALF_UP))
                .durationMonths(durationMonths)
                .status(CreditStatus.PENDING)
                .channel(channel)
                .createdAt(Instant.now())
                .createdEventId(UUID.randomUUID().toString())
                .build();
        CreditRequest saved = repository.save(request);
        eventPublisher.publishEvent(CreditEvent.created(saved)); // envoye apres le commit
        return saved;
    }

    @Transactional
    public CreditRequest decide(String reference, boolean accept, String reason, String advisorName) {
        if (reason == null || reason.isBlank()) {
            throw new InvalidCreditRequestException("Le motif de la decision est obligatoire.");
        }
        CreditRequest request = findByReference(reference);
        if (request.getStatus() != CreditStatus.PENDING) {
            throw new AlreadyDecidedException("La demande " + reference + " a deja ete traitee ("
                    + request.getStatus() + ") : la decision est definitive.");
        }
        request.setStatus(accept ? CreditStatus.ACCEPTED : CreditStatus.REFUSED);
        request.setDecisionReason(reason.trim());
        request.setDecidedBy(advisorName);
        request.setDecidedAt(Instant.now());
        request.setDecisionEventId(UUID.randomUUID().toString());
        CreditRequest saved = repository.save(request);
        eventPublisher.publishEvent(CreditEvent.decided(saved));
        return saved;
    }

    /** Republie l'evenement de decision AVEC LE MEME identifiant (test d'idempotence). */
    @Transactional
    public CreditRequest replayDecision(String reference) {
        CreditRequest request = findByReference(reference);
        if (request.getStatus() == CreditStatus.PENDING || request.getDecisionEventId() == null) {
            throw new InvalidCreditRequestException("La demande " + reference + " n'a pas encore ete traitee.");
        }
        eventPublisher.publishEvent(CreditEvent.decided(request));
        return request;
    }

    @Transactional(readOnly = true)
    public CreditRequest findByReference(String reference) {
        return repository.findByReference(reference)
                .orElseThrow(() -> new CreditRequestNotFoundException("Demande introuvable : " + reference));
    }

    /** Un client ne voit que ses demandes ; un conseiller voit toutes les demandes. */
    @Transactional(readOnly = true)
    public CreditRequest findForUser(String reference, String userId, boolean advisor) {
        CreditRequest request = findByReference(reference);
        if (!advisor && !request.getCustomerId().equals(userId)) {
            throw new ForbiddenOperationException("Cette demande ne vous appartient pas.");
        }
        return request;
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> findByCustomer(String customerId) {
        return repository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> search(CreditStatus status, LocalDate from, LocalDate to) {
        return repository.findInPeriod(startOf(from), endOf(to)).stream()
                .filter(c -> status == null || c.getStatus() == status)
                .collect(Collectors.toList());
    }

    /** Indicateurs du tableau de bord : memes chiffres pour les deux canaux. */
    @Transactional(readOnly = true)
    public DashboardView dashboard(LocalDate from, LocalDate to) {
        List<CreditRequest> requests = repository.findInPeriod(startOf(from), endOf(to));
        long pending = requests.stream().filter(c -> c.getStatus() == CreditStatus.PENDING).count();
        long accepted = requests.stream().filter(c -> c.getStatus() == CreditStatus.ACCEPTED).count();
        long refused = requests.stream().filter(c -> c.getStatus() == CreditStatus.REFUSED).count();

        Double average = requests.stream()
                .filter(c -> c.getDecidedAt() != null)
                .mapToLong(c -> Duration.between(c.getCreatedAt(), c.getDecidedAt()).toSeconds())
                .average()
                .stream().boxed().findFirst().orElse(null);

        Map<String, Long> byChannel = new java.util.LinkedHashMap<>();
        for (DepositChannel channel : DepositChannel.values()) {
            DepositChannel current = channel;
            byChannel.put(channel.name(), requests.stream().filter(c -> c.getChannel() == current).count());
        }
        return new DashboardView(requests.size(), pending, accepted, refused, average,
                humanDuration(average), byChannel, from, to);
    }

    static String humanDuration(Double seconds) {
        if (seconds == null) {
            return "-";
        }
        long total = Math.round(seconds);
        long days = total / 86400;
        long hours = (total % 86400) / 3600;
        long minutes = (total % 3600) / 60;
        long secs = total % 60;
        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append(" j ");
        if (hours > 0 || days > 0) sb.append(hours).append(" h ");
        if (minutes > 0 || hours > 0 || days > 0) sb.append(minutes).append(" min ");
        if (days == 0 && hours == 0) sb.append(secs).append(" s");
        return sb.toString().trim();
    }

    private String newReference() {
        String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String reference;
        do {
            StringBuilder suffix = new StringBuilder();
            for (int i = 0; i < 5; i++) {
                suffix.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            }
            reference = "CRD-" + date + "-" + suffix;
        } while (repository.existsByReference(reference));
        return reference;
    }

    private static Instant startOf(LocalDate from) {
        return from == null ? Instant.EPOCH : from.atStartOfDay(ZoneId.systemDefault()).toInstant();
    }

    private static Instant endOf(LocalDate to) {
        return to == null ? FAR_FUTURE : to.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant();
    }
}
