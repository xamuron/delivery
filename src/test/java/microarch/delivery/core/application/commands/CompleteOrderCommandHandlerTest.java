package microarch.delivery.core.application.commands;

import libs.ddd.DomainEventPublisher;
import microarch.delivery.core.domain.model.courier.Assignment;
import microarch.delivery.core.domain.model.courier.AssignmentStatus;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class CompleteOrderCommandHandlerTest {
    private final CourierRepository courierRepository = mock(CourierRepository.class);
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final DomainEventPublisher domainEventPublisher = mock(DomainEventPublisher.class);

    @Test
    void shouldCompleteOrderAndAssignmentWhenCourierIsNearby() {
        // Arrange
        var location = Location.create(5, 5).getValue();
        var destination = Location.create(5, 6).getValue();
        var volume = Volume.create(5_000).getValue();
        var order = Order.create(UUID.randomUUID(), volume, destination).getValue();
        var courier = Courier.create("Иван", location).getValue();
        assertThat(courier.takeOrder(order).isSuccess()).isTrue();
        assertThat(order.assign().isSuccess()).isTrue();
        when(courierRepository.findById(courier.getId())).thenReturn(Optional.of(courier));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        var handler = new CompleteOrderCommandHandlerImpl(courierRepository, orderRepository, domainEventPublisher);
        var command = CompleteOrderCommand.create(courier.getId(), order.getId()).getValue();

        // Act
        var result = handler.handle(command);

        // Assert
        assertThat(result.isSuccess()).isTrue();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(courier.getAssignments().get(0).getStatus()).isEqualTo(AssignmentStatus.COMPLETED);
        verify(courierRepository).update(courier);
        verify(orderRepository).update(order);
    }

    @Test
    void shouldNotCompleteOrderOrSaveChangesWhenCourierIsTooFar() {
        // Arrange
        var location = Location.create(5, 5).getValue();
        var destination = Location.create(5, 7).getValue();
        var volume = Volume.create(5_000).getValue();
        var order = Order.create(UUID.randomUUID(), volume, destination).getValue();
        var courier = Courier.create("Иван", location).getValue();
        assertThat(courier.takeOrder(order).isSuccess()).isTrue();
        assertThat(order.assign().isSuccess()).isTrue();
        when(courierRepository.findById(courier.getId())).thenReturn(Optional.of(courier));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        var handler = new CompleteOrderCommandHandlerImpl(courierRepository, orderRepository, domainEventPublisher);
        var command = CompleteOrderCommand.create(courier.getId(), order.getId()).getValue();

        // Act
        var result = handler.handle(command);

        // Assert
        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Assignment.Errors.courierTooFar());
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ASSIGNED);
        assertThat(courier.getAssignments().get(0).getStatus()).isEqualTo(AssignmentStatus.ASSIGNED);
        verify(courierRepository, never()).update(any(Courier.class));
        verify(orderRepository, never()).update(any(Order.class));
    }
}
