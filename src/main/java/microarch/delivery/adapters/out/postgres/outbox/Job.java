package microarch.delivery.adapters.out.postgres.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import libs.ddd.DomainEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import microarch.delivery.core.ports.DomainEventProducer;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class Job {
    private final DomainEventProducer producer;
    private final OutboxJpaRepository jpa;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelay = 1_000)
    public void run() {
        var messages = jpa.findUnprocessedMessages();
        for (var message : messages) {
            try {
                var eventClass = Class.forName(message.getEventType()).asSubclass(DomainEvent.class);
                var event = objectMapper.readValue(message.getPayload(), eventClass);

                producer.produce(event);

                message.markAsProcessed();
            } catch (Exception ex) {
                message.scheduleRetry();
                log.error("Не удалось опубликовать сообщение Outbox {}", message.getId(), ex);
            }
            jpa.save(message);
        }
    }
}
