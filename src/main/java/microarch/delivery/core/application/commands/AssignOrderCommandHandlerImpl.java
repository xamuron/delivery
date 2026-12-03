package microarch.delivery.core.application.commands;

import libs.errs.Error;
import libs.errs.UnitResult;
import microarch.delivery.core.domain.services.OrderDispatcherService;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssignOrderCommandHandlerImpl implements AssignOrderCommandHandler {
    private final OrderRepository orderRepository;
    private final CourierRepository courierRepository;
    private final OrderDispatcherService orderDispatcherService;

    public AssignOrderCommandHandlerImpl(OrderRepository orderRepository, CourierRepository courierRepository,
                                         OrderDispatcherService orderDispatcherService) {
        this.orderRepository = orderRepository;
        this.courierRepository = courierRepository;
        this.orderDispatcherService = orderDispatcherService;
    }

    @Override
    @Transactional
    public UnitResult<Error> handle(AssignOrderCommand command) {
        var orderOpt = orderRepository.findAnyCreated();
        if (orderOpt.isEmpty()) {
            return UnitResult.failure(Errors.thereAreNoCreatedOrders());
        }

        var order = orderOpt.get();
        var couriers = courierRepository.findAll();
        var dispatchResult = orderDispatcherService.dispatch(order, couriers);
        if (dispatchResult.isFailure()) {
            return UnitResult.failure(dispatchResult.getError());
        }

        courierRepository.update(dispatchResult.getValue());
        orderRepository.update(order);
        return UnitResult.success();
    }

    public static class Errors {
        public static Error thereAreNoCreatedOrders() {
            return Error.of("there.are.no.created.orders", "Нет новых заказов для назначения");
        }
    }
}
