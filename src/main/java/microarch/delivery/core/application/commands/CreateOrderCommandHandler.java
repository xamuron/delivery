package microarch.delivery.core.application.commands;

import libs.errs.Result;
import libs.errs.Error;

import java.util.UUID;

public interface CreateOrderCommandHandler {
    Result<UUID, Error> handle(CreateOrderCommand command);
}
