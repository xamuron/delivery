package microarch.delivery.core.domain.model.order;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import libs.ddd.Aggregate;
import libs.errs.GeneralErrors;
import libs.errs.Guard;
import libs.errs.Result;
import libs.errs.Error;
import libs.errs.UnitResult;
import lombok.Getter;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderCompletedDomainEvent;

import java.util.UUID;

@Entity
@Table(name = "orders")
@Getter
public class Order extends Aggregate<UUID> {

    @Embedded
    private Location location;

    @Embedded
    @AttributeOverride(name = "value", column = @Column(name = "volume"))
    private Volume volume;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    protected Order() {
    }

    private Order(UUID basketId, Volume volume, Location location) {
        super(basketId);
        this.location = location;
        this.volume = volume;
        this.status = OrderStatus.CREATED;
    }

    public static Result<Order, Error> create(UUID basketId, Volume volume, Location location) {
        var error = Guard.againstNullOrEmpty(basketId, "orderId");
        if (error != null) {
            return Result.failure(error);
        }
        if (volume == null) {
            return Result.failure(GeneralErrors.valueIsRequired("volume"));
        }
        if (location == null) {
            return Result.failure(GeneralErrors.valueIsRequired("location"));
        }
        return Result.success(new Order(basketId, volume, location));
    }

    public UnitResult<Error> assign() {
        if (this.status != OrderStatus.CREATED) return UnitResult.failure(Errors.orderMustBeInCreatedStatusForAssign());
        this.status = OrderStatus.ASSIGNED;
        raiseDomainEvent(new OrderAssignedDomainEvent(getId()));
        return UnitResult.success();
    }

    public UnitResult<Error> complete() {
        if (this.status != OrderStatus.ASSIGNED) return UnitResult.failure(Errors.orderMustBeInAssignedStatusForComplete());
        this.status = OrderStatus.COMPLETED;
        raiseDomainEvent(new OrderCompletedDomainEvent(getId()));
        return UnitResult.success();
    }

    public static class Errors {
        public static Error orderMustBeInCreatedStatusForAssign() {
            return Error.of("order.must.be.in.created.status", "Назначить можно только заказ в статусе Создан");
        }

        public static Error orderMustBeInAssignedStatusForComplete() {
            return Error.of("order.must.be.in.assigned.status", "Завершить можно только заказ в статусе Назначен");
        }
    }
}
