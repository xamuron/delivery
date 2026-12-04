package microarch.delivery.core.application.queries;

import libs.errs.Result;
import libs.errs.Error;
import microarch.delivery.core.application.queries.dto.OrderDto;

import java.util.List;

public interface GetNotCompletedOrdersQueryHandler {

    Result<List<OrderDto>, Error> handle(GetNotCompletedOrdersQuery query);

}
