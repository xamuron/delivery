package microarch.delivery.core.domain.model.courier;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import libs.ddd.BaseEntity;
import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.Guard;
import libs.errs.Result;
import libs.errs.UnitResult;
import lombok.Getter;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;

import java.util.UUID;

@Entity
@Table(name = "assignments")
@Getter
public class Assignment extends BaseEntity<UUID> {

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Embedded
    @AttributeOverride(
            name = "value",
            column = @Column(name = "volume", nullable = false)
    )
    private Volume volume;

    @Embedded
    private Location location;

    @Enumerated(EnumType.STRING)
    private AssignmentStatus status;

    protected Assignment() {
    }

    private Assignment(UUID orderId, Volume volume, Location location) {
        super(UUID.randomUUID());
        this.orderId = orderId;
        this.volume = volume;
        this.location = location;
        this.status = AssignmentStatus.ASSIGNED;
    }

    public static Result<Assignment, Error> create(UUID orderId, Volume volume, Location location) {
        // проверка уникальности orderId по идее как понимаю будет возложена на самого Courier в будущем
        var error = Guard.againstNullOrEmpty(orderId, "orderId");
        if (error != null) {
            return Result.failure(error);
        }

        if (volume == null) {
            return Result.failure(GeneralErrors.valueIsRequired("volume"));
        }

        if (location == null) {
            return Result.failure(GeneralErrors.valueIsRequired("location"));
        }

        return Result.success(new Assignment(orderId, volume, location));
    }

    UnitResult<Error> completeAssignment(Location courierLocation) {
        if (courierLocation == null) return UnitResult.failure(GeneralErrors.valueIsRequired("courierLocation"));
        if (this.status == AssignmentStatus.COMPLETED)  return UnitResult.failure(Errors.assignmentAlreadyCompleted());
        if (courierLocation.calculateDistance(this.location) > 1) return UnitResult.failure(Errors.courierTooFar());

        this.status = AssignmentStatus.COMPLETED;
        return UnitResult.success();
    }

    public static class Errors {
        public static Error assignmentAlreadyCompleted() {
            return Error.of("assignment.already.completed", "Назначение уже завершено");
        }

        public static Error courierTooFar() {
            return Error.of("assignment.courier.too.far", "Для заврешения курьер должен находиться не далее одного шага от доставки");
        }
    }
}
