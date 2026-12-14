package microarch.delivery.adapters.out.postgres.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import libs.ddd.Aggregate;
import libs.ddd.DomainEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

@Primary
@Repository
@RequiredArgsConstructor
public class OutboxDomainEventPublisher implements DomainEventPublisher {
    private final OutboxJpaRepository jpa;
    private final ObjectMapper objectMapper;

    @Override
    public void publish(Iterable<? extends Aggregate<?>> aggregates) {
        for (var aggregate : aggregates) {
            for (var event : aggregate.getDomainEvents()) {
                String payload;
                try {
                    payload = objectMapper.writeValueAsString(event);
                } catch (JsonProcessingException ex) {
                    throw new IllegalStateException("Не удалось сериализовать доменное событие для Outbox", ex);
                }

                var message = new OutboxMessage(
                        event.getEventId(),
                        event.getClass().getName(),
                        aggregate.getId().toString(),
                        aggregate.getClass().getSimpleName(),
                        payload,
                        event.getOccurredOnUtc()
                );
                jpa.save(message);
            }
            aggregate.clearDomainEvents();
        }
    }
}
