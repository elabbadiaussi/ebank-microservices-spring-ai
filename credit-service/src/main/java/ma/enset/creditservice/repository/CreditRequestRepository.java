package ma.enset.creditservice.repository;

import ma.enset.creditservice.entities.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, String> {
    List<CreditRequest> findByClientIdOrderByCreatedAtDesc(String clientId);

    /** Demandes déposées dans la période : start inclus, end exclu. */
    List<CreditRequest> findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(Instant start, Instant end);

    Optional<CreditRequest> findByConfirmationId(String confirmationId);
}
