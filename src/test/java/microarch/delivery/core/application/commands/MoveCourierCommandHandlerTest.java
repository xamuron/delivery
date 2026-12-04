package microarch.delivery.core.application.commands;

import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.ports.CourierRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class MoveCourierCommandHandlerTest {
    private final CourierRepository  courierRepository = mock(CourierRepository.class);

    @Test
    void MoveCourierCommandHandler_ShouldBeSuccess_WhenParamsAreCorrect() {
        // Arrange
        var courier = Courier.create("Иван", Location.create(5, 5).getValue()).getValue();
        var newLocation = Location.create(5, 6);

        when(courierRepository.findById(courier.getId())).thenReturn(Optional.of(courier));
        var handler = new MoveCourierCommandHandlerImpl(courierRepository);
        var command = MoveCourierCommand.move(courier.getId(), newLocation.getValue()).getValue();

        // Act
        var result = handler.handle(command);

        // Assert
        assertThat(result.isSuccess()).isTrue();
        assertThat(courier.getLocation()).isEqualTo(newLocation.getValue());
        verify(courierRepository).update(courier);
    }
}
