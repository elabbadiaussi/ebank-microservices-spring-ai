package ma.enset.creditservice.events;

import ma.enset.creditservice.enums.Channel;
import ma.enset.creditservice.enums.CreditStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record CreditEvent(
        String eventId,
        Type type,
        Instant occurredAt,
        String reference,
        String clientId,
        Channel channel,
        BigDecimal amount,
        int durationMonths,
        CreditStatus status,
        String decisionReason) {

    public enum Type {
        DEMANDE_CREEE, DEMANDE_TRAITEE
    }
}
