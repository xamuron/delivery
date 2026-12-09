package microarch.delivery.core.application.commands;

import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.GeoClient;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CreateOrderCommandHandlerImpl implements CreateOrderCommandHandler {
    private final OrderRepository orderRepository;
    private final GeoClient geoClient;

    public CreateOrderCommandHandlerImpl(OrderRepository orderRepository, GeoClient geoClient) {
        this.orderRepository = orderRepository;
        this.geoClient = geoClient;
    }

    @Transactional
    public Result<UUID, Error> handle(CreateOrderCommand command) {
        var orderOpt = orderRepository.findById(command.getOrderId());
        if (orderOpt.isEmpty()) {

            var location = geoClient.getLocation(command.getStreet());
            var orderCreateResult = Order.create(command.getOrderId(), command.getVolume(), location);
            if (orderCreateResult.isFailure())
                return Result.failure(orderCreateResult.getError());
            var order = orderCreateResult.getValue();

            orderRepository.save(order);
            return Result.success(order.getId());
        }
        return Result.success(orderOpt.get().getId());
    }
}
