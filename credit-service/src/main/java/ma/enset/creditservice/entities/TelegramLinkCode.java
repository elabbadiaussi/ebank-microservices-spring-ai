package ma.enset.creditservice.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** Code à usage unique créé depuis une session Angular authentifiée. */
@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class TelegramLinkCode {
    @Id
    private String code;
    private String clientId;
    private String clientName;
    private Instant expiresAt;
}
