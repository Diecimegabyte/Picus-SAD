package picus.archfixture.bad.orders.domain;

public interface OrderRepository {
    Order findById(String id);
}
