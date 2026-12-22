package microarch.delivery.adapters.out.postgres.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import libs.ddd.DomainEvent;
import microarch.delivery.adapters.out.postgres.PostgresIntegrationTestBase;
import microarch.delivery.config.JacksonConfig;
import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.ports.DomainEventProducer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.assertArg;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ContextConfiguration(classes = OutboxJobIntegrationTest.Config.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class OutboxJobIntegrationTest extends PostgresIntegrationTestBase {
    @Configuration(proxyBeanMethods = false)
    @EntityScan(basePackages = {
            "microarch.delivery.core.domain.model",
            "microarch.delivery.adapters.out.postgres.outbox"
    })
    @EnableJpaRepositories(basePackageClasses = OutboxJpaRepository.class)
    @Import({Job.class, JacksonConfig.class})
    static class Config {
    }

    @Autowired
    private Job job;

    @Autowired
    private OutboxJpaRepository repository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private DomainEventProducer producer;

    @Test
    void canRetryFailedSendAndSkipProcessedMessage() throws Exception {
        var event = new OrderAssignedDomainEvent(UUID.randomUUID());
        var message = repository.save(new OutboxMessage(
                event.getEventId(), event.getClass().getName(), event.getOrderId().toString(), "Order",
                objectMapper.writeValueAsString(event), event.getOccurredOnUtc()));
        doThrow(new IllegalStateException("Ошибка отправки в Kafka")).doNothing()
                .when(producer).produce(any(DomainEvent.class));

        var beforeAttempt = Instant.now();
        job.run();

        var failed = repository.findById(message.getId()).orElseThrow();
        assertThat(failed.getProcessedOnUtc()).isNull();
        assertThat(failed.getNextAttemptOnUtc()).isAfter(beforeAttempt);
        verify(producer).produce(any(DomainEvent.class));

        jdbcTemplate.update("""
                UPDATE outbox SET next_attempt_on_utc = CURRENT_TIMESTAMP + INTERVAL '1 hour'
                WHERE id = ?
                """, message.getId());
        job.run();
        verifyNoMoreInteractions(producer);

        jdbcTemplate.update("""
                UPDATE outbox SET next_attempt_on_utc = CURRENT_TIMESTAMP - INTERVAL '1 second'
                WHERE id = ?
                """, message.getId());
        job.run();

        var processed = repository.findById(message.getId()).orElseThrow();
        assertThat(processed.getProcessedOnUtc()).isNotNull();

        job.run();

        verify(producer, times(2)).produce(assertArg(restored -> {
            assertThat(restored.getEventId()).isEqualTo(event.getEventId());
            assertThat(restored).isInstanceOfSatisfying(OrderAssignedDomainEvent.class,
                    assigned -> assertThat(assigned.getOrderId()).isEqualTo(event.getOrderId()));
        }));
        verifyNoMoreInteractions(producer);
    }

    @Test
    void canProcessValidMessageAfterFullBatchOfInvalidPayloads() throws Exception {
        var oldestTime = Instant.now().minusSeconds(120);
        for (int i = 0; i < 20; i++) {
            repository.save(new OutboxMessage(
                    UUID.randomUUID(), OrderAssignedDomainEvent.class.getName(), UUID.randomUUID().toString(),
                    "Order", "invalid-json", oldestTime.plusSeconds(i)));
        }
        var event = new OrderAssignedDomainEvent(UUID.randomUUID());
        var validMessage = repository.save(new OutboxMessage(
                event.getEventId(), event.getClass().getName(), event.getOrderId().toString(), "Order",
                objectMapper.writeValueAsString(event), oldestTime.plusSeconds(60)));

        job.run();

        verifyNoInteractions(producer);
        assertThat(repository.findAll()).allSatisfy(message -> {
            assertThat(message.getProcessedOnUtc()).isNull();
            if (!message.getId().equals(validMessage.getId())) {
                assertThat(message.getNextAttemptOnUtc()).isNotNull();
            }
        });
        jdbcTemplate.update("""
                UPDATE outbox SET next_attempt_on_utc = CURRENT_TIMESTAMP + INTERVAL '1 hour'
                WHERE next_attempt_on_utc IS NOT NULL
                """);
        assertThat(repository.findUnprocessedMessages())
                .extracting(message -> message.getId()).containsExactly(validMessage.getId());

        jdbcTemplate.update("""
                UPDATE outbox SET next_attempt_on_utc = CURRENT_TIMESTAMP - INTERVAL '1 second'
                WHERE next_attempt_on_utc IS NOT NULL
                """);
        job.run();

        assertThat(repository.findById(validMessage.getId()).orElseThrow().getProcessedOnUtc()).isNotNull();
        assertThat(repository.findAll()).filteredOn(message -> !message.getId().equals(validMessage.getId()))
                .hasSize(20).allSatisfy(message -> assertThat(message.getProcessedOnUtc()).isNull());
        verify(producer).produce(assertArg(restored ->
                assertThat(restored.getEventId()).isEqualTo(event.getEventId())));
        verifyNoMoreInteractions(producer);
    }
}
