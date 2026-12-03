package microarch.delivery.core.application.queries;

import microarch.delivery.adapters.out.postgres.PostgresIntegrationTestBase;
import microarch.delivery.core.application.queries.dto.LocationDto;
import microarch.delivery.core.application.queries.dto.OrderDto;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
public class GetNotCompletedOrdersQueryHandlerIntegrationTest extends PostgresIntegrationTestBase {
    @Autowired
    OrderRepository orderRepository;

    @Autowired
    GetNotCompletedOrdersQueryHandlerImpl handler;

    @Test
    void shouldReturnOnlyCreatedAndAssignedOrders() {
        // Arrange
        var volume = Volume.create(5_000).getValue();
        var createdOrder = Order.create(
                UUID.randomUUID(), volume, Location.create(1, 2).getValue()
        ).getValue();
        var assignedOrder = Order.create(
                UUID.randomUUID(), volume, Location.create(3, 4).getValue()
        ).getValue();
        var completedOrder = Order.create(
                UUID.randomUUID(), volume, Location.create(5, 6).getValue()
        ).getValue();
        assertThat(assignedOrder.assign().isSuccess()).isTrue();
        assertThat(completedOrder.assign().isSuccess()).isTrue();
        assertThat(completedOrder.complete().isSuccess()).isTrue();

        orderRepository.save(createdOrder);
        orderRepository.save(assignedOrder);
        orderRepository.save(completedOrder);

        // Act
        var query = new GetNotCompletedOrdersQuery();
        var result = handler.handle(query);

        // Assert
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue()).containsExactlyInAnyOrder(
                new OrderDto(createdOrder.getId(), new LocationDto(1, 2)),
                new OrderDto(assignedOrder.getId(), new LocationDto(3, 4))
        );
    }
}
