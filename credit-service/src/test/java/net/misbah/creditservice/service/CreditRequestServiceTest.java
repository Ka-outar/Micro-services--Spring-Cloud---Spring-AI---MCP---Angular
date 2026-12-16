package net.misbah.creditservice.service;

import net.misbah.creditservice.dto.DashboardView;
import net.misbah.creditservice.entities.CreditRequest;
import net.misbah.creditservice.enums.CreditStatus;
import net.misbah.creditservice.enums.DepositChannel;
import net.misbah.creditservice.events.CreditEvent;
import net.misbah.creditservice.exceptions.AlreadyDecidedException;
import net.misbah.creditservice.exceptions.ForbiddenOperationException;
import net.misbah.creditservice.exceptions.InvalidCreditRequestException;
import net.misbah.creditservice.repository.CreditRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CreditRequestServiceTest {
    private CreditRequestRepository repository;
    private ApplicationEventPublisher publisher;
    private CreditRequestService service;

    @BeforeEach
    void setUp() {
        repository = mock(CreditRequestRepository.class);
        publisher = mock(ApplicationEventPublisher.class);
        service = new CreditRequestService(repository, publisher);
        when(repository.save(any(CreditRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(repository.existsByReference(anyString())).thenReturn(false);
    }

    private CreditRequest pending(String reference, String customerId) {
        return CreditRequest.builder().reference(reference).customerId(customerId).customerName("Client")
                .amount(new BigDecimal("5000.00")).durationMonths(12).status(CreditStatus.PENDING)
                .channel(DepositChannel.ANGULAR).createdAt(Instant.now())
                .createdEventId("evt-created").build();
    }

    @Test
    void createStoresPendingRequestWithReferenceAndPublishesCreatedEvent() {
        CreditRequest created = service.create("user-1", "Amina", new BigDecimal("20000"), 48, DepositChannel.TELEGRAM);

        assertEquals(CreditStatus.PENDING, created.getStatus());
        assertEquals(DepositChannel.TELEGRAM, created.getChannel());
        assertEquals("user-1", created.getCustomerId());
        assertTrue(created.getReference().startsWith("CRD-"));

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(publisher).publishEvent(captor.capture());
        CreditEvent event = (CreditEvent) captor.getValue();
        assertEquals(CreditEvent.CREATED, event.type());
        assertEquals(created.getReference(), event.reference());
        assertNotNull(event.eventId());
    }

    @Test
    void createRejectsInvalidAmountAndDuration() {
        assertThrows(InvalidCreditRequestException.class,
                () -> service.create("u", "n", new BigDecimal("10"), 12, DepositChannel.ANGULAR));
        assertThrows(InvalidCreditRequestException.class,
                () -> service.create("u", "n", new BigDecimal("5000"), 1, DepositChannel.ANGULAR));
        assertThrows(InvalidCreditRequestException.class,
                () -> service.create("u", "n", null, 12, DepositChannel.ANGULAR));
    }

    @Test
    void decideKeepsDecisionAndPublishesDecidedEvent() {
        CreditRequest request = pending("CRD-1", "user-1");
        when(repository.findByReference("CRD-1")).thenReturn(Optional.of(request));

        CreditRequest decided = service.decide("CRD-1", true, "Dossier complet", "Salma");

        assertEquals(CreditStatus.ACCEPTED, decided.getStatus());
        assertEquals("Dossier complet", decided.getDecisionReason());
        assertNotNull(decided.getDecidedAt());
        assertNotNull(decided.getDecisionEventId());

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(publisher).publishEvent(captor.capture());
        CreditEvent event = (CreditEvent) captor.getValue();
        assertEquals(CreditEvent.DECIDED, event.type());
        assertEquals(decided.getDecisionEventId(), event.eventId());
    }

    @Test
    void decideRequiresReasonAndCannotBeChangedAfterwards() {
        CreditRequest request = pending("CRD-2", "user-1");
        when(repository.findByReference("CRD-2")).thenReturn(Optional.of(request));

        assertThrows(InvalidCreditRequestException.class, () -> service.decide("CRD-2", false, "  ", "Salma"));

        service.decide("CRD-2", false, "Revenus insuffisants", "Salma");
        assertThrows(AlreadyDecidedException.class, () -> service.decide("CRD-2", true, "Finalement oui", "Salma"));
        assertEquals(CreditStatus.REFUSED, request.getStatus());
    }

    @Test
    void clientCannotReadSomeoneElsesRequestButAdvisorCan() {
        CreditRequest request = pending("CRD-3", "owner");
        when(repository.findByReference("CRD-3")).thenReturn(Optional.of(request));

        assertSame(request, service.findForUser("CRD-3", "owner", false));
        assertThrows(ForbiddenOperationException.class, () -> service.findForUser("CRD-3", "other", false));
        assertSame(request, service.findForUser("CRD-3", "other", true));
    }

    @Test
    void replayRepublishesTheSameEventId() {
        CreditRequest request = pending("CRD-4", "user-1");
        request.setStatus(CreditStatus.ACCEPTED);
        request.setDecidedAt(Instant.now());
        request.setDecisionEventId("evt-decided");
        when(repository.findByReference("CRD-4")).thenReturn(Optional.of(request));

        service.replayDecision("CRD-4");

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(publisher).publishEvent(captor.capture());
        assertEquals("evt-decided", ((CreditEvent) captor.getValue()).eventId());
    }

    @Test
    void dashboardCountsStatusesAndComputesAverageDelayForBothChannels() {
        Instant created = Instant.parse("2026-12-01T10:00:00Z");
        CreditRequest accepted = pending("A", "u1");
        accepted.setCreatedAt(created);
        accepted.setStatus(CreditStatus.ACCEPTED);
        accepted.setDecidedAt(created.plus(Duration.ofHours(2)));
        CreditRequest refused = pending("B", "u2");
        refused.setChannel(DepositChannel.TELEGRAM);
        refused.setCreatedAt(created);
        refused.setStatus(CreditStatus.REFUSED);
        refused.setDecidedAt(created.plus(Duration.ofHours(4)));
        CreditRequest waiting = pending("C", "u3");
        waiting.setChannel(DepositChannel.TELEGRAM);

        when(repository.findInPeriod(any(Instant.class), any(Instant.class)))
                .thenReturn(List.of(accepted, refused, waiting));

        DashboardView view = service.dashboard(null, null);

        assertEquals(3, view.total());
        assertEquals(1, view.pending());
        assertEquals(1, view.accepted());
        assertEquals(1, view.refused());
        assertEquals(3 * 3600.0, view.averageDecisionSeconds(), 0.001);
        assertEquals(1L, view.byChannel().get("ANGULAR"));
        assertEquals(2L, view.byChannel().get("TELEGRAM"));
    }

    @Test
    void humanDurationIsReadable() {
        assertEquals("-", CreditRequestService.humanDuration(null));
        assertEquals("45 s", CreditRequestService.humanDuration(45.0));
        assertEquals("2 h 30 min", CreditRequestService.humanDuration(9000.0));
    }
}
