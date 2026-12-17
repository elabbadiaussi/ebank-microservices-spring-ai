package ma.enset.ebankbot.credit;

import java.math.BigDecimal;

/** Ce que le client veut faire, d'après son message. Les valeurs absentes du message restent null. */
public record CreditIntent(Action action, BigDecimal amount, Integer durationMonths) {

    public enum Action {
        DEMANDE_CREDIT, SUIVI, AUTRE
    }
}
