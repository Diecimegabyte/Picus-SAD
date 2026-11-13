package picus.archfixture.good.orders.application;

import picus.archfixture.good.orders.api.OrderQueryService;
import picus.archfixture.good.orders.api.OrderView;
import picus.archfixture.good.orders.domain.Order;
import picus.archfixture.good.orders.domain.OrderRepository;
import picus.archfixture.good.stock.api.StockQueryService;

public class OrderService implements OrderQueryService {
    private Order order;
    private OrderRepository repository;
    private StockQueryService stock;

    @Override
    public OrderView findOrder(String id) {
        throw new UnsupportedOperationException();
    }
}
