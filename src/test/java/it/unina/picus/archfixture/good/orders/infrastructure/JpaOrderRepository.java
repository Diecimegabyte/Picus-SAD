package it.unina.picus.archfixture.good.orders.infrastructure;

import it.unina.picus.archfixture.good.orders.domain.Order;
import it.unina.picus.archfixture.good.orders.domain.OrderRepository;

public class JpaOrderRepository implements OrderRepository {
    @Override
    public Order findById(String id) {
        throw new UnsupportedOperationException();
    }
}
