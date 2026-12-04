package microarch.delivery.core.application.queries.dto;

import java.util.UUID;

public record OrderDto(UUID id, LocationDto location) {

    public OrderDto(UUID id, Integer x, Integer y) {
        this(id, new LocationDto(x, y));
    }
}
