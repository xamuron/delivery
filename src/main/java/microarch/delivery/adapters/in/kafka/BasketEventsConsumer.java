package microarch.delivery.adapters.in.kafka;

import com.google.protobuf.InvalidProtocolBufferException;
import lombok.RequiredArgsConstructor;
import microarch.delivery.core.application.commands.CreateOrderCommand;
import microarch.delivery.core.application.commands.CreateOrderCommandHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import queues.basket.events.BasketEventsProto;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BasketEventsConsumer {
    private final CreateOrderCommandHandler createOrderCommandHandler;

    @KafkaListener(topics = "${app.kafka.basket-events-topic}")
    public void listen(byte[] message) {
        BasketEventsProto.BasketConfirmedIntegrationEvent event;
        try {
            event = BasketEventsProto.BasketConfirmedIntegrationEvent.parseFrom(message);
        } catch (InvalidProtocolBufferException ex) {
            throw new IllegalArgumentException("Не удалось разобрать событие корзины из Protobuf", ex);
        }

        var address = event.getAddress();
        var commandResult = CreateOrderCommand.create(
                UUID.fromString(event.getBasketId()),
                address.getCountry(),
                address.getCity(),
                address.getStreet(),
                address.getHouse(),
                address.getApartment(),
                event.getVolume()
        );
        if (commandResult.isFailure()) {
            throw new IllegalArgumentException("Некорректное событие корзины: " + commandResult.getError());
        }

        var result = createOrderCommandHandler.handle(commandResult.getValue());
        if (result.isFailure()) {
            throw new IllegalStateException("Не удалось создать заказ из события корзины: " + result.getError());
        }
    }
}
