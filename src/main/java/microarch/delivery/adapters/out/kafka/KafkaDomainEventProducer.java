package microarch.delivery.adapters.out.kafka;

import com.google.protobuf.Message;
import libs.ddd.DomainEvent;
import lombok.RequiredArgsConstructor;
import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderCompletedDomainEvent;
import microarch.delivery.core.ports.DomainEventProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import queues.order.events.OrderEventsProto;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

@Component
@RequiredArgsConstructor
public class KafkaDomainEventProducer implements DomainEventProducer {
    private final KafkaTemplate<String, byte[]> kafkaTemplate;

    @Value("${app.kafka.order-events-topic}")
    private String topic;

    @Override
    public void produce(DomainEvent event) {
        try {
            switch (event) {
                case OrderAssignedDomainEvent e -> {
                    var integrationEvent = OrderEventsProto.OrderAssignedIntegrationEvent.newBuilder()
                            .setOrderId(e.getOrderId().toString())
                            .build();
                    sendIntegrationEvent(e.getOrderId(), integrationEvent);
                }
                case OrderCompletedDomainEvent e -> {
                    var integrationEvent = OrderEventsProto.OrderCompletedIntegrationEvent.newBuilder()
                            .setOrderId(e.getOrderId().toString())
                            .build();
                    sendIntegrationEvent(e.getOrderId(), integrationEvent);
                }
                default -> throw new IllegalArgumentException("Неизвестный тип доменного события: " + event.getClass().getName());
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Отправка события заказа в Kafka прервана", ex);
        } catch (ExecutionException ex) {
            throw new RuntimeException("Не удалось отправить событие заказа в Kafka", ex);
        }
    }

    private void sendIntegrationEvent(UUID orderId, Message integrationEvent)
            throws InterruptedException, ExecutionException {
        var record = new ProducerRecord<>(topic, orderId.toString(), integrationEvent.toByteArray());
        record.headers().add("eventType",
                integrationEvent.getDescriptorForType().getFullName().getBytes(StandardCharsets.UTF_8));
        kafkaTemplate.send(record).get();
    }
}
