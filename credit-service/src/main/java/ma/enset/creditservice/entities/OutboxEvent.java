package ma.enset.creditservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Événement enregistré dans la même transaction que la demande, puis envoyé à Kafka. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class OutboxEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String reference;
    @Column(length = 4000)
    private String payload;
    private Instant sentAt;

    public OutboxEvent(String reference, String payload) {
        this.reference = reference;
        this.payload = payload;
    }
}
