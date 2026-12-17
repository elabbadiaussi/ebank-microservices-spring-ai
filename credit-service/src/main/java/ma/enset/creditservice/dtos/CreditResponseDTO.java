package ma.enset.creditservice.dtos;

import ma.enset.creditservice.entities.CreditRequest;
import ma.enset.creditservice.enums.Channel;
import ma.enset.creditservice.enums.CreditStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record CreditResponseDTO(
        String reference, String clientName, BigDecimal amount, int durationMonths, Channel channel,
        CreditStatus status, Instant createdAt, Instant decidedAt, String decisionReason) {

    public static CreditResponseDTO from(CreditRequest c) {
        return new CreditResponseDTO(c.getReference(), c.getClientName(), c.getAmount(), c.getDurationMonths(),
                c.getChannel(), c.getStatus(), c.getCreatedAt(), c.getDecidedAt(), c.getDecisionReason());
    }
}
