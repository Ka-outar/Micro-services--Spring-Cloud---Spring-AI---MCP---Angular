package net.misbah.notificationservice.events;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.misbah.notificationservice.service.NotificationService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Consomme les evenements de decision publies par credit-service. */
@Component
public class CreditDecisionConsumer {
    private static final Logger log = LoggerFactory.getLogger(CreditDecisionConsumer.class);

    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;

    public CreditDecisionConsumer(ObjectMapper objectMapper, NotificationService notificationService) {
        this.objectMapper = objectMapper;
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = "${ebank.kafka.topics.decided}", groupId = "${spring.kafka.consumer.group-id}")
    public void onDecision(ConsumerRecord<String, String> record) {
        CreditEvent event;
        try {
            event = objectMapper.readValue(record.value(), CreditEvent.class);
        } catch (Exception e) {
            log.error("Message illisible ignore (partition={}, offset={})", record.partition(), record.offset(), e);
            return;
        }
        if (!CreditEvent.DECIDED.equals(event.type())) {
            return;
        }
        log.info("Evenement recu : {} cle={} partition={} offset={}",
                event.eventId(), record.key(), record.partition(), record.offset());
        notificationService.handleDecision(event);
    }
}
