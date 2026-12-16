package net.misbah.notificationservice.service;

import net.misbah.notificationservice.entities.Notification;
import net.misbah.notificationservice.events.CreditEvent;
import net.misbah.notificationservice.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationServiceTest {
    private NotificationRepository repository;
    private NotificationService service;

    @BeforeEach
    void setUp() {
        repository = mock(NotificationRepository.class);
        service = new NotificationService(repository);
    }

    private CreditEvent decision(String eventId, String status, String reason) {
        return new CreditEvent(eventId, CreditEvent.DECIDED, "CRD-1", "user-1", "Amina",
                new BigDecimal("5000"), 12, status, "TELEGRAM", reason, "Salma", Instant.now());
    }

    @Test
    void firstEventCreatesExactlyOneNotification() {
        when(repository.existsByEventId("evt-1")).thenReturn(false);

        assertTrue(service.handleDecision(decision("evt-1", "ACCEPTED", "Dossier complet")));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(repository, times(1)).save(captor.capture());
        Notification saved = captor.getValue();
        assertEquals("evt-1", saved.getEventId());
        assertEquals("user-1", saved.getCustomerId());
        assertTrue(saved.getMessage().contains("acceptee"));
        assertTrue(saved.getMessage().contains("Dossier complet"));
    }

    @Test
    void replayedEventDoesNotCreateADuplicate() {
        when(repository.existsByEventId("evt-1")).thenReturn(true);

        assertFalse(service.handleDecision(decision("evt-1", "ACCEPTED", "Dossier complet")));

        verify(repository, never()).save(any(Notification.class));
    }

    @Test
    void uniqueConstraintViolationIsAbsorbedAsDuplicate() {
        when(repository.existsByEventId("evt-2")).thenReturn(false);
        when(repository.save(any(Notification.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertFalse(service.handleDecision(decision("evt-2", "REFUSED", "Revenus insuffisants")));
    }

    @Test
    void incompleteEventIsIgnored() {
        assertFalse(service.handleDecision(decision(null, "ACCEPTED", null)));
        verify(repository, never()).save(any(Notification.class));
    }
}
