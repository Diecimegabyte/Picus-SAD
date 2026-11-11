package it.unina.picus.archfixture.bad.orders.domain;

public interface OrderRepository {
    Order findById(String id);
}
