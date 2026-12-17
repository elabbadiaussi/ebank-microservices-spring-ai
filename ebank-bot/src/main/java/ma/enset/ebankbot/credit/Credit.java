package ma.enset.ebankbot.credit;

import java.math.BigDecimal;

/** Demande retournée par les outils MCP de credit-service. */
public record Credit(String reference, BigDecimal amount, int durationMonths, String status, String decisionReason) {
}
