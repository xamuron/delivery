package microarch.delivery.adapters.out.postgres.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface OutboxJpaRepository extends JpaRepository<OutboxMessage, UUID> {
    @Query(value = """
            SELECT id,
                   event_type,
                   aggregate_id,
                   aggregate_type,
                   payload,
                   occurred_on_utc,
                   processed_on_utc,
                   next_attempt_on_utc
            FROM outbox
            WHERE processed_on_utc IS NULL
              AND (next_attempt_on_utc IS NULL OR next_attempt_on_utc <= CURRENT_TIMESTAMP)
            ORDER BY COALESCE(next_attempt_on_utc, occurred_on_utc), occurred_on_utc
            LIMIT 20
            """, nativeQuery = true)
    List<OutboxMessage> findUnprocessedMessages();
}
