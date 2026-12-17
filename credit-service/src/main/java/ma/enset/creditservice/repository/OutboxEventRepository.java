package ma.enset.creditservice.repository;

import ma.enset.creditservice.entities.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {
    List<OutboxEvent> findTop50BySentAtIsNullOrderById();
}
