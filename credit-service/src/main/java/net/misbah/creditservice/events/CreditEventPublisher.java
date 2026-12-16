package net.misbah.creditservice.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publie les evenements sur Kafka APRES le commit de la transaction : un evenement
 * n'est jamais emis pour une demande qui n'a pas ete enregistree en base.
 * La cle Kafka est la reference de la demande (ordre garanti par demande).
 */
@Component
public class CreditEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(CreditEventPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String createdTopic;
    private final String decidedTopic;

    public CreditEventPublisher(KafkaTemplate<String, String> kafkaTemplate,
                                ObjectMapper objectMapper,
                                @Value("${ebank.kafka.topics.created}") String createdTopic,
                                @Value("${ebank.kafka.topics.decided}") String decidedTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.createdTopic = createdTopic;
        this.decidedTopic = decidedTopic;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCreditEvent(CreditEvent event) {
        String topic = CreditEvent.CREATED.equals(event.type()) ? createdTopic : decidedTopic;
        String payload;
        try {
            payload = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            log.error("Serialisation impossible de l'evenement {}", event.eventId(), e);
            return;
        }
        try {
            kafkaTemplate.send(topic, event.reference(), payload).whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Echec d'envoi de l'evenement {} sur {}", event.eventId(), topic, ex);
                } else {
                    log.info("Evenement {} ({}) publie sur {} cle={} partition={} offset={}",
                            event.eventId(), event.type(), topic, event.reference(),
                            result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
                }
            });
        } catch (Exception ex) {
            log.error("Kafka indisponible, evenement {} non publie", event.eventId(), ex);
        }
    }
}
