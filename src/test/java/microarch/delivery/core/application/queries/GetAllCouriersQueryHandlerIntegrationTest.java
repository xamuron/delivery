package microarch.delivery.core.application.queries;

import microarch.delivery.adapters.out.postgres.PostgresIntegrationTestBase;
import microarch.delivery.core.application.queries.dto.CourierDto;
import microarch.delivery.core.application.queries.dto.LocationDto;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.ports.CourierRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
public class GetAllCouriersQueryHandlerIntegrationTest extends PostgresIntegrationTestBase {
    @Autowired
    CourierRepository courierRepository;

    @Autowired
    GetAllCouriersQueryHandlerImpl handler;

    @Test
    void shouldReturnAllCouriers() {
        // Arrange
        var courier1 = Courier.create("Иван", Location.create(1,1).getValue()).getValue();
        var courier2 = Courier.create("Петр", Location.create(2,2).getValue()).getValue();

        courierRepository.save(courier1);
        courierRepository.save(courier2);

        // Act
        var query = new GetAllCouriersQuery();
        var result = handler.handle(query);

        // Assert
        assertThat(result.isSuccess()).isTrue();
        var response = result.getValue();
        assertThat(response).containsExactlyInAnyOrder(
                new CourierDto(courier1.getId(), courier1.getName(), new LocationDto(1, 1)),
                new CourierDto(courier2.getId(), courier2.getName(), new LocationDto(2, 2))
        );
    }
}
