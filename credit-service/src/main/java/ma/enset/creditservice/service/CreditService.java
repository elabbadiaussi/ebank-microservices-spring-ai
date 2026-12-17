package ma.enset.creditservice.service;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.enset.creditservice.dtos.CreditRequestDTO;
import ma.enset.creditservice.dtos.CreditStatsDTO;
import ma.enset.creditservice.dtos.DecisionDTO;
import ma.enset.creditservice.entities.CreditRequest;
import ma.enset.creditservice.enums.Channel;
import ma.enset.creditservice.enums.CreditStatus;
import ma.enset.creditservice.events.CreditEvent;
import ma.enset.creditservice.events.CreditEventOutbox;
import ma.enset.creditservice.exceptions.AlreadyDecidedException;
import ma.enset.creditservice.exceptions.CreditNotFoundException;
import ma.enset.creditservice.repository.CreditRequestRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.OptionalDouble;
import java.util.UUID;

/** Règles communes aux deux canaux. L'identité du client est toujours vérifiée par l'appelant. */
@Service
@Validated
@RequiredArgsConstructor
public class CreditService {
    private final CreditRequestRepository creditRepository;
    private final CreditEventOutbox outbox;
    @Value("${credit.zone}")
    private ZoneId zone;

    /** confirmationId est null depuis Angular. */
    @Transactional
    public CreditRequest submit(@Valid CreditRequestDTO request, String clientId, String clientName,
                                Channel channel, String confirmationId) {
        if (confirmationId != null) {
            var existing = creditRepository.findByConfirmationId(confirmationId);
            if (existing.isPresent()) {
                return existing.get();
            }
        }
        CreditRequest credit = creditRepository.save(CreditRequest.builder()
                .reference("CR-" + UUID.randomUUID().toString().substring(0, 13).toUpperCase())
                .clientId(clientId)
                .clientName(clientName)
                .amount(request.amount())
                .durationMonths(request.durationMonths())
                .channel(channel)
                .status(CreditStatus.EN_ATTENTE)
                .createdAt(Instant.now())
                .confirmationId(confirmationId)
                .build());
        outbox.add(CreditEvent.Type.DEMANDE_CREEE, credit);
        return credit;
    }

    @Transactional
    public CreditRequest decide(String reference, @Valid DecisionDTO decision, String decidedBy) {
        CreditRequest credit = getByReference(reference);
        if (credit.getStatus() != CreditStatus.EN_ATTENTE) {
            throw new AlreadyDecidedException(reference);
        }
        credit.setStatus(decision.accepted() ? CreditStatus.ACCEPTEE : CreditStatus.REFUSEE);
        credit.setDecisionReason(decision.reason());
        credit.setDecidedBy(decidedBy);
        credit.setDecidedAt(Instant.now());
        outbox.add(CreditEvent.Type.DEMANDE_TRAITEE, credit);
        return credit;
    }

    public CreditRequest getByReference(String reference) {
        return creditRepository.findById(reference).orElseThrow(() -> new CreditNotFoundException(reference));
    }

    public List<CreditRequest> getByClient(String clientId) {
        return creditRepository.findByClientIdOrderByCreatedAtDesc(clientId);
    }

    /** Les deux dates sont incluses ; null signifie sans limite. */
    public List<CreditRequest> getByPeriod(LocalDate from, LocalDate to) {
        Instant start = from == null ? Instant.EPOCH : from.atStartOfDay(zone).toInstant();
        Instant end = to == null ? Instant.parse("9999-01-01T00:00:00Z") : to.plusDays(1).atStartOfDay(zone).toInstant();
        return creditRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(start, end);
    }

    public CreditStatsDTO getStats(LocalDate from, LocalDate to) {
        List<CreditRequest> credits = getByPeriod(from, to);
        OptionalDouble average = credits.stream()
                .filter(c -> c.getDecidedAt() != null)
                .mapToLong(c -> Duration.between(c.getCreatedAt(), c.getDecidedAt()).toSeconds())
                .average();
        return new CreditStatsDTO(
                count(credits, CreditStatus.EN_ATTENTE),
                count(credits, CreditStatus.ACCEPTEE),
                count(credits, CreditStatus.REFUSEE),
                average.isPresent() ? average.getAsDouble() : null);
    }

    private static long count(List<CreditRequest> credits, CreditStatus status) {
        return credits.stream().filter(c -> c.getStatus() == status).count();
    }
}
