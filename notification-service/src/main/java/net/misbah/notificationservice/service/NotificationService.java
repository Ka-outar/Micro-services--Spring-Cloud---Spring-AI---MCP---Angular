package net.misbah.notificationservice.service;

import net.misbah.notificationservice.entities.Notification;
import net.misbah.notificationservice.events.CreditEvent;
import net.misbah.notificationservice.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    /**
     * Cree la notification d'une decision. Idempotent : si l'evenement (meme eventId) a deja
     * ete traite, rien n'est cree. Pas de @Transactional ici pour pouvoir absorber la violation
     * de contrainte d'unicite sans marquer une transaction englobante en rollback.
     *
     * @return true si une nouvelle notification a ete creee
     */
    public boolean handleDecision(CreditEvent event) {
        if (event.eventId() == null || event.customerId() == null || event.reference() == null) {
            log.warn("Evenement incomplet ignore : {}", event);
            return false;
        }
        if (repository.existsByEventId(event.eventId())) {
            log.info("Evenement {} deja traite : aucun doublon cree", event.eventId());
            return false;
        }
        boolean accepted = "ACCEPTED".equals(event.status());
        String message = "Votre demande de credit " + event.reference() + " a ete "
                + (accepted ? "acceptee" : "refusee") + "."
                + (event.decisionReason() != null ? " Motif : " + event.decisionReason() : "");
        try {
            repository.save(Notification.builder()
                    .eventId(event.eventId())
                    .customerId(event.customerId())
                    .reference(event.reference())
                    .status(event.status())
                    .message(message)
                    .createdAt(Instant.now())
                    .seen(false)
                    .build());
            log.info("Notification creee pour la demande {} (evenement {})", event.reference(), event.eventId());
            return true;
        } catch (DataIntegrityViolationException duplicate) {
            log.info("Evenement {} traite en parallele : doublon ignore", event.eventId());
            return false;
        }
    }
}
