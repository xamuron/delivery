package microarch.delivery.adapters.out.postgres;

import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
public class OrderRepositoryIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    OrderRepository repository;

    @Test
    void canAddOrder() {
        // Arrange
        var basketId = UUID.randomUUID();
        var volume = Volume.create(5_000).getValue();
        var location = Location.create(5, 5).getValue();
        var order = Order.create(basketId, volume, location).getValue();

        // Act
        repository.save(order);
        var loaded = repository.findById(order.getId());

        // Assert
        assertThat(loaded).isPresent();
        assertThat(loaded.get().getStatus()).isEqualTo(order.getStatus());
        assertThat(loaded.get().getId()).isEqualTo(order.getId());
        assertThat(loaded.get().getVolume()).isEqualTo(volume);
        assertThat(loaded.get().getLocation()).isEqualTo(location);
    }

    @Test
    void canFindAnyCreatedOrder() {
        // Arrange
        var volume = Volume.create(5_000).getValue();
        var location = Location.create(5, 5).getValue();
        var createdOrder = Order.create(UUID.randomUUID(), volume, location).getValue();
        var assignedOrder = Order.create(UUID.randomUUID(), volume, location).getValue();
        var completedOrder = Order.create(UUID.randomUUID(), volume, location).getValue();
        assertThat(assignedOrder.assign().isSuccess()).isTrue();
        assertThat(completedOrder.assign().isSuccess()).isTrue();
        assertThat(completedOrder.complete().isSuccess()).isTrue();

        repository.save(assignedOrder);
        repository.save(completedOrder);
        repository.save(createdOrder);

        // Act
        var loaded = repository.findAnyCreated();

        // Assert
        assertThat(loaded).isPresent();
        assertThat(loaded.get().getId()).isEqualTo(createdOrder.getId());
        assertThat(loaded.get().getStatus()).isEqualTo(OrderStatus.CREATED);
    }

    @Test
    void canFindAllAssignedOrders() {
        // Arrange
        var volume = Volume.create(5_000).getValue();
        var location = Location.create(5, 5).getValue();
        var firstAssignedOrder = Order.create(UUID.randomUUID(), volume, location).getValue();
        var secondAssignedOrder = Order.create(UUID.randomUUID(), volume, location).getValue();
        var createdOrder = Order.create(UUID.randomUUID(), volume, location).getValue();
        var completedOrder = Order.create(UUID.randomUUID(), volume, location).getValue();
        assertThat(firstAssignedOrder.assign().isSuccess()).isTrue();
        assertThat(secondAssignedOrder.assign().isSuccess()).isTrue();
        assertThat(completedOrder.assign().isSuccess()).isTrue();
        assertThat(completedOrder.complete().isSuccess()).isTrue();

        repository.save(firstAssignedOrder);
        repository.save(secondAssignedOrder);
        repository.save(createdOrder);
        repository.save(completedOrder);

        // Act
        var loaded = repository.findAllAssigned();

        // Assert
        assertThat(loaded)
                .extracting(Order::getId)
                .containsExactlyInAnyOrder(firstAssignedOrder.getId(), secondAssignedOrder.getId());
        assertThat(loaded).allMatch(order -> order.getStatus() == OrderStatus.ASSIGNED);
    }

}
