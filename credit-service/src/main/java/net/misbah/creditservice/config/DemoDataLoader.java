package net.misbah.creditservice.config;

import net.misbah.creditservice.entities.CreditRequest;
import net.misbah.creditservice.enums.CreditStatus;
import net.misbah.creditservice.enums.DepositChannel;
import net.misbah.creditservice.repository.CreditRequestRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Donnees fictives de demonstration (client2) : permet de tester qu'un autre client
 * ne peut pas consulter ces demandes et d'avoir un delai moyen de decision non vide.
 * Aucun evenement Kafka n'est emis pour ces donnees.
 */
@Component
public class DemoDataLoader implements CommandLineRunner {
    public static final String CLIENT2_ID = "0a1b2c3d-0000-4000-8000-000000000002";

    private final CreditRequestRepository repository;

    public DemoDataLoader(CreditRequestRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        Instant twoDaysAgo = Instant.now().minus(Duration.ofDays(2));
        repository.save(CreditRequest.builder()
                .reference("CRD-DEMO-0001").customerId(CLIENT2_ID).customerName("Youssef Bennani")
                .amount(new BigDecimal("50000.00")).durationMonths(60)
                .status(CreditStatus.PENDING).channel(DepositChannel.ANGULAR)
                .createdAt(twoDaysAgo).createdEventId(UUID.randomUUID().toString()).build());
        repository.save(CreditRequest.builder()
                .reference("CRD-DEMO-0002").customerId(CLIENT2_ID).customerName("Youssef Bennani")
                .amount(new BigDecimal("120000.00")).durationMonths(120)
                .status(CreditStatus.ACCEPTED).channel(DepositChannel.TELEGRAM)
                .createdAt(twoDaysAgo).decidedAt(twoDaysAgo.plus(Duration.ofHours(3)))
                .decisionReason("Dossier complet").decidedBy("Salma Idrissi")
                .createdEventId(UUID.randomUUID().toString()).decisionEventId(UUID.randomUUID().toString()).build());
    }
}
