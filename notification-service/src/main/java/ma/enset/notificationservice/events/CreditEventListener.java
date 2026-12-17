package ma.enset.notificationservice.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.notificationservice.entities.Notification;
import ma.enset.notificationservice.repository.NotificationRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class CreditEventListener {
    private final NotificationRepository notificationRepository;
    private final ObjectMapper objectMapper;

    /** eventId est la clé primaire : un événement reçu plusieurs fois ne crée qu'une notification. */
    @KafkaListener(topics = "${credit.events.topic}")
    public void onEvent(String payload) throws JsonProcessingException {
        CreditEvent event = objectMapper.readValue(payload, CreditEvent.class);
        if (!"DEMANDE_TRAITEE".equals(event.type())) {
            return;
        }
        if (notificationRepository.existsById(event.eventId())) {
            log.info("Événement {} déjà traité, ignoré", event.eventId());
            return;
        }
        String decision = "ACCEPTEE".equals(event.status()) ? "acceptée" : "refusée";
        notificationRepository.save(new Notification(event.eventId(), event.clientId(), event.reference(),
                "Votre demande " + event.reference() + " a été " + decision + ". Motif : " + event.decisionReason(),
                Instant.now()));
        log.info("Notification créée pour la demande {}", event.reference());
    }
}
