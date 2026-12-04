package microarch.delivery.core.application.queries;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.core.application.queries.dto.OrderDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class GetNotCompletedOrdersQueryHandlerImpl implements GetNotCompletedOrdersQueryHandler {

    private final EntityManager em;

    public GetNotCompletedOrdersQueryHandlerImpl(EntityManager em) {
        this.em = em;
    }

    @Override
    @Transactional
    public Result<List<OrderDto>, Error> handle(GetNotCompletedOrdersQuery query) {
        String sql = """
                SELECT id, x_coordinate, y_coordinate
                FROM orders
                WHERE status IN ('CREATED', 'ASSIGNED')
               """;

        var queryResult = (List<OrderDto>) em.createNativeQuery(sql, OrderDto.class).getResultList();
        return Result.success(queryResult);
    }
}
