package microarch.delivery.core.application.commands;

import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Random;
import java.util.UUID;

@Service
public class CreateOrderCommandHandlerImpl implements CreateOrderCommandHandler {
    private final OrderRepository orderRepository;

    public CreateOrderCommandHandlerImpl(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional
    public Result<UUID, Error> handle(CreateOrderCommand command) {
        var orderOpt = orderRepository.findById(command.getOrderId());
        if (orderOpt.isEmpty()) {

            // В будущем будем получать локацию по Адресу, пока случайная локация
            Random random = new Random();
            var x = random.nextInt(10) + 1;
            var y = random.nextInt(10) + 1;
            var location = Location.create(x, y);
            var orderCreateResult = Order.create(command.getOrderId(), command.getVolume(), location.getValue());
            if (orderCreateResult.isFailure())
                return Result.failure(orderCreateResult.getError());
            var order = orderCreateResult.getValue();

            orderRepository.save(order);
            return Result.success(order.getId());
        }
        return Result.success(orderOpt.get().getId());
    }
}
