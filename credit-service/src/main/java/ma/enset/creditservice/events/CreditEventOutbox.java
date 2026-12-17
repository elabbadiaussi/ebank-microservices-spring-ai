package ma.enset.creditservice.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import ma.enset.creditservice.entities.CreditRequest;
import ma.enset.creditservice.entities.OutboxEvent;
import ma.enset.creditservice.repository.OutboxEventRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CreditEventOutbox {
    private final OutboxEventRepository outboxRepository;
    private final ObjectMapper objectMapper;

    /** À appeler dans la transaction qui modifie la demande : les deux sont enregistrées, ou aucune. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void add(CreditEvent.Type type, CreditRequest credit) {
        CreditEvent event = new CreditEvent(UUID.randomUUID().toString(), type, Instant.now(),
                credit.getReference(), credit.getClientId(), credit.getChannel(), credit.getAmount(),
                credit.getDurationMonths(), credit.getStatus(), credit.getDecisionReason());
        try {
            outboxRepository.save(new OutboxEvent(credit.getReference(), objectMapper.writeValueAsString(event)));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
