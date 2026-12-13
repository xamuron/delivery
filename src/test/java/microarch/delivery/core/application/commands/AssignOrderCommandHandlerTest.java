package microarch.delivery.core.application.commands;

import libs.ddd.DomainEventPublisher;
import libs.errs.Result;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.services.OrderDispatcherService;
import microarch.delivery.core.domain.services.OrderDispatcherServiceImpl;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

public class AssignOrderCommandHandlerTest {
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final CourierRepository courierRepository = mock(CourierRepository.class);
    private final OrderDispatcherService dispatcher = mock(OrderDispatcherService.class);
    private final DomainEventPublisher domainEventPublisher = mock(DomainEventPublisher.class);

    @Test
    void shouldSaveOrderAndSelectedCourierWhenDispatchSucceeds() {
        // Arrange
        var location = Location.create(5, 5).getValue();
        var volume = Volume.create(5_000).getValue();
        var order = Order.create(UUID.randomUUID(), volume, location).getValue();
        var courier = Courier.create("Иван", location).getValue();
        var couriers = List.of(courier);
        when(orderRepository.findAnyCreated()).thenReturn(Optional.of(order));
        when(courierRepository.findAll()).thenReturn(couriers);
        when(dispatcher.dispatch(order, couriers)).thenReturn(Result.success(courier));
        var handler = new AssignOrderCommandHandlerImpl(orderRepository, courierRepository, dispatcher, domainEventPublisher);

        // Act
        var result = handler.handle(new AssignOrderCommand());

        // Assert
        assertThat(result.isSuccess()).isTrue();
        verify(courierRepository).update(courier);
        verify(orderRepository).update(order);
    }

    @Test
    void shouldReturnErrorWhenThereAreNoCreatedOrders() {
        // Arrange
        when(orderRepository.findAnyCreated()).thenReturn(Optional.empty());
        var handler = new AssignOrderCommandHandlerImpl(orderRepository, courierRepository, dispatcher, domainEventPublisher);

        // Act
        var result = handler.handle(new AssignOrderCommand());

        // Assert
        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(AssignOrderCommandHandlerImpl.Errors.thereAreNoCreatedOrders());
        verifyNoInteractions(courierRepository, dispatcher);
        verify(orderRepository, never()).update(any(Order.class));
    }

    @Test
    void shouldNotSaveChangesWhenDispatchFails() {
        // Arrange
        var location = Location.create(5, 5).getValue();
        var volume = Volume.create(5_000).getValue();
        var order = Order.create(UUID.randomUUID(), volume, location).getValue();
        List<Courier> couriers = List.of();
        var error = OrderDispatcherServiceImpl.Errors.thereAreNoCouriers();
        when(orderRepository.findAnyCreated()).thenReturn(Optional.of(order));
        when(courierRepository.findAll()).thenReturn(couriers);
        when(dispatcher.dispatch(order, couriers)).thenReturn(Result.failure(error));
        var handler = new AssignOrderCommandHandlerImpl(orderRepository, courierRepository, dispatcher, domainEventPublisher);

        // Act
        var result = handler.handle(new AssignOrderCommand());

        // Assert
        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(error);
        verify(courierRepository, never()).update(any(Courier.class));
        verify(orderRepository, never()).update(any(Order.class));
    }
}
