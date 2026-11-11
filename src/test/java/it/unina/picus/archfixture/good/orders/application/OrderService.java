package it.unina.picus.archfixture.good.orders.application;

import it.unina.picus.archfixture.good.orders.api.OrderQueryService;
import it.unina.picus.archfixture.good.orders.api.OrderView;
import it.unina.picus.archfixture.good.orders.domain.Order;
import it.unina.picus.archfixture.good.orders.domain.OrderRepository;
import it.unina.picus.archfixture.good.stock.api.StockQueryService;

public class OrderService implements OrderQueryService {
    private Order order;
    private OrderRepository repository;
    private StockQueryService stock;

    @Override
    public OrderView findOrder(String id) {
        throw new UnsupportedOperationException();
    }
}
