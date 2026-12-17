package ma.enset.creditservice.events;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.creditservice.entities.OutboxEvent;
import ma.enset.creditservice.repository.OutboxEventRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * Envoie à Kafka les événements déjà enregistrés en base. Si Kafka est arrêté, ils partent à son retour.
 * Un arrêt entre l'envoi et la mise à jour de sentAt peut répéter un événement : les consommateurs
 * ignorent les doublons grâce à eventId.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPublisher {
    private final OutboxEventRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    @Value("${credit.events.topic}")
    private String topic;

    @Scheduled(fixedDelayString = "${credit.outbox.delay}", initialDelayString = "${credit.outbox.delay}")
    public void publishPending() {
        for (OutboxEvent event : outboxRepository.findTop50BySentAtIsNullOrderById()) {
            try {
                kafkaTemplate.send(topic, event.getReference(), event.getPayload()).get(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                // L'ordre des événements doit être gardé : on reprendra au même point
                log.warn("Kafka indisponible, événement conservé pour {} : {}", event.getReference(), e.getMessage());
                return;
            }
            event.setSentAt(Instant.now());
            outboxRepository.save(event);
        }
    }
}
