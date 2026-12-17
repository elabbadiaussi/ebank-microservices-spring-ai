package ma.enset.creditservice.repository;

import ma.enset.creditservice.entities.TelegramLink;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelegramLinkRepository extends JpaRepository<TelegramLink, Long> {
    boolean existsByClientId(String clientId);
}
