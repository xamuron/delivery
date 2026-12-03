package microarch.delivery.core.application.commands;

import libs.ddd.DomainEventPublisher;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThat;

public class CreateOrderCommandHandlerTest {
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final DomainEventPublisher domainEventPublisher = mock(DomainEventPublisher.class);

    @Test
    void CreateOrderCommandHandler_ShouldBeSuccess_WhenParamsAreCorrect() {
        // Arrange
        UUID basketId = UUID.randomUUID();
        int volume = 10000;
        String country = "Россия";
        String city = "Москва";
        String street = "Тверская";
        String house = "1";
        String apartment = "2";

        when(orderRepository.findById(basketId)).thenReturn(Optional.empty());
        var handler = new CreateOrderCommandHandlerImpl(orderRepository);
        var command = CreateOrderCommand.create(basketId, country, city, street, house, apartment, volume).getValue();

        // Act
       var result = handler.handle(command);

        // Assert
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue()).isEqualTo(basketId);
        verify(orderRepository).save(
                argThat(order -> order != null && order.getId().equals(basketId))
        );
    }
}
