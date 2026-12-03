package microarch.delivery.core.application.commands;

import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.UnitResult;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompleteOrderCommandHandlerImpl implements CompleteOrderCommandHandler {
    private final CourierRepository courierRepository;
    private final OrderRepository orderRepository;

    public CompleteOrderCommandHandlerImpl(CourierRepository courierRepository, OrderRepository orderRepository) {
        this.courierRepository = courierRepository;
        this.orderRepository = orderRepository;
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

        var assignmentOpt = courier.getAssignments().stream()
                .filter(assignment -> assignment.getOrderId().equals(order.getId()))
                .findFirst();
        if (assignmentOpt.isEmpty()) {
            return UnitResult.failure(GeneralErrors.notFound("assignment", order.getId()));
        }

        var assignmentResult = courier.completeAssignment(assignmentOpt.get().getId());
        if (assignmentResult.isFailure()) {
            return UnitResult.failure(assignmentResult.getError());
        }

        var orderResult = order.complete();
        if (orderResult.isFailure()) {
            return UnitResult.failure(orderResult.getError());
        }

        courierRepository.update(courier);
        orderRepository.update(order);
        return UnitResult.success();
    }
}
