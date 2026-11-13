package picus.archfixture.good.orders.infrastructure;

import picus.archfixture.good.orders.domain.Order;
import picus.archfixture.good.orders.domain.OrderRepository;

public class JpaOrderRepository implements OrderRepository {
    @Override
    public Order findById(String id) {
        throw new UnsupportedOperationException();
    }
}
