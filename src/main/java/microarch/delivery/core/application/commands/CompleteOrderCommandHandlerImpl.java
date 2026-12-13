package microarch.delivery.core.application.commands;

import libs.ddd.DomainEventPublisher;
import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.UnitResult;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CompleteOrderCommandHandlerImpl implements CompleteOrderCommandHandler {
    private final CourierRepository courierRepository;
    private final OrderRepository orderRepository;
    private final DomainEventPublisher domainEventPublisher;

    public CompleteOrderCommandHandlerImpl(CourierRepository courierRepository, OrderRepository orderRepository,
                                           DomainEventPublisher domainEventPublisher) {
        this.courierRepository = courierRepository;
        this.orderRepository = orderRepository;
        this.domainEventPublisher = domainEventPublisher;
    }

    @Override
    @Transactional
    public UnitResult<Error> handle(CompleteOrderCommand command) {
        var courierOpt = courierRepository.findById(command.getCourierId());
        if (courierOpt.isEmpty()) {
            return UnitResult.failure(GeneralErrors.notFound("courier", command.getCourierId()));
        }

        var orderOpt = orderRepository.findById(command.getOrderId());
        if (orderOpt.isEmpty()) {
            return UnitResult.failure(GeneralErrors.notFound("order", command.getOrderId()));
        }

        var courier = courierOpt.get();
        var order = orderOpt.get();
        if (order.getStatus() != OrderStatus.ASSIGNED) {
            return UnitResult.failure(Order.Errors.orderMustBeInAssignedStatusForComplete());
        }

        var completeAssignmentResult = courier.completeAssignment(order.getId());
        if (completeAssignmentResult.isFailure()) {
            return UnitResult.failure(completeAssignmentResult.getError());
        }

        var orderResult = order.complete();
        if (orderResult.isFailure()) {
            return UnitResult.failure(orderResult.getError());
        }

        courierRepository.update(courier);
        orderRepository.update(order);
        domainEventPublisher.publish(List.of(order));
        return UnitResult.success();
    }
}
