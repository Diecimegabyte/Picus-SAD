package it.unina.picus.archfixture.good.orders.domain;

public interface OrderRepository {
    Order findById(String id);
}
