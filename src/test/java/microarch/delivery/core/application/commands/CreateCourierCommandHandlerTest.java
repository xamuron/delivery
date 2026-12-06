package microarch.delivery.core.application.commands;

import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.ports.CourierRepository;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

public class CreateCourierCommandHandlerTest {
    private final CourierRepository courierRepository = mock(CourierRepository.class);

    @Test
    void CreateCourierCommandHandler_ShouldBeSuccess_WhenParamsAreCorrect() {
        // Arrange

        var handler = new CreateCourierCommandHandlerImpl(courierRepository);
        var command = CreateCourierCommand.create("Иван").getValue();

        // Act
        var result = handler.handle(command);

        // Assert
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue()).isNotNull();
        verify(courierRepository).save(
                argThat(courier ->
                        courier != null
                        && courier.getId().equals(result.getValue())
                        && courier.getName().equals(command.getName())
                )
        );
        verify(courierRepository).save(any(Courier.class));
    }
}
