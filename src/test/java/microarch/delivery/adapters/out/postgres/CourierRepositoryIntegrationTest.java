package microarch.delivery.adapters.out.postgres;

import microarch.delivery.core.domain.model.courier.AssignmentStatus;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
public class CourierRepositoryIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    CourierRepository repository;

    @Autowired
    OrderRepository orderRepository;

    @Test
    void canAddCourierWithAssignment() {
        // Arrange
        var location = Location.create(5, 5).getValue();
        var volume = Volume.create(5_000).getValue();
        var order = Order.create(UUID.randomUUID(), volume, location).getValue();
        orderRepository.save(order);
        var courier = Courier.create("Petya", location).getValue();
        assertThat(courier.takeOrder(order).isSuccess()).isTrue();
        var assignmentId = courier.getAssignments().get(0).getId();

        // Act
        repository.save(courier);
        var loaded = repository.findById(courier.getId());

        // Assert
        assertThat(loaded).isPresent();
        var savedCourier = loaded.get();
        assertThat(savedCourier.getId()).isEqualTo(courier.getId());
        assertThat(savedCourier.getName()).isEqualTo("Petya");
        assertThat(savedCourier.getLocation()).isEqualTo(location);
        assertThat(savedCourier.getMaxVolume().getValue()).isEqualTo(20_000);
        assertThat(savedCourier.getAssignments()).hasSize(1);
        var assignment = savedCourier.getAssignments().get(0);
        assertThat(assignment.getId()).isEqualTo(assignmentId);
        assertThat(assignment.getOrderId()).isEqualTo(order.getId());
        assertThat(assignment.getVolume()).isEqualTo(volume);
        assertThat(assignment.getLocation()).isEqualTo(location);
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.ASSIGNED);
    }

    @Test
    void canUpdateCourierAndAssignment() {
        // Arrange
        var location = Location.create(5, 5).getValue();
        var destination = Location.create(6, 5).getValue();
        var volume = Volume.create(5_000).getValue();
        var order = Order.create(UUID.randomUUID(), volume, destination).getValue();
        orderRepository.save(order);
        var courier = Courier.create("Petya", location).getValue();
        assertThat(courier.takeOrder(order).isSuccess()).isTrue();
        repository.save(courier);

        var courierToUpdate = repository.findById(courier.getId()).orElseThrow();
        var assignmentId = courierToUpdate.getAssignments().get(0).getId();
        assertThat(courierToUpdate.moveTo(destination).isSuccess()).isTrue();
        assertThat(courierToUpdate.completeAssignment(order.getId()).isSuccess()).isTrue();

        // Act
        repository.update(courierToUpdate);
        var loaded = repository.findById(courier.getId());

        // Assert
        assertThat(loaded).isPresent();
        assertThat(loaded.get().getLocation()).isEqualTo(destination);
        assertThat(loaded.get().getAssignments()).hasSize(1);
        var assignment = loaded.get().getAssignments().get(0);
        assertThat(assignment.getId()).isEqualTo(assignmentId);
        assertThat(assignment.getOrderId()).isEqualTo(order.getId());
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.COMPLETED);
    }

    @Test
    void canFindCourierById() {
        // Arrange
        var firstLocation = Location.create(1, 5).getValue();
        var secondLocation = Location.create(6, 5).getValue();
        var firstCourier = Courier.create("Petya", firstLocation).getValue();
        var secondCourier = Courier.create("Vasya", secondLocation).getValue();
        repository.save(firstCourier);
        repository.save(secondCourier);

        // Act
        var loaded = repository.findById(secondCourier.getId());

        // Assert
        assertThat(loaded).isPresent();
        assertThat(loaded.get().getId()).isEqualTo(secondCourier.getId());
        assertThat(loaded.get().getName()).isEqualTo("Vasya");
        assertThat(loaded.get().getLocation()).isEqualTo(secondLocation);
    }
}
