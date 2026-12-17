package ma.enset.creditservice.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** Association vérifiée entre un compte Telegram et un client Keycloak. */
@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class TelegramLink {
    @Id
    private Long telegramUserId;
    private String clientId;
    private String clientName;
    private Instant linkedAt;
}
