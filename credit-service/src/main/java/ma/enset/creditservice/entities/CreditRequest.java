package ma.enset.creditservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.enset.creditservice.enums.Channel;
import ma.enset.creditservice.enums.CreditStatus;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditRequest {
    @Id
    private String reference;
    /** Identifiant du client dans Keycloak (claim sub), jamais fourni par le client lui-même. */
    @Column(nullable = false)
    private String clientId;
    private String clientName;
    private BigDecimal amount;
    private int durationMonths;
    @Enumerated(EnumType.STRING)
    private Channel channel;
    @Enumerated(EnumType.STRING)
    private CreditStatus status;
    private Instant createdAt;
    private Instant decidedAt;
    private String decisionReason;
    private String decidedBy;
    /** Identifiant de la confirmation Telegram : un nouvel essai ne crée pas une deuxième demande. */
    @Column(unique = true)
    private String confirmationId;
    /** Empêche deux conseillers de décider en même temps. */
    @Version
    private Long version;
}
