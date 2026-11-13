package picus.archfixture.bad.orders.api;

import picus.archfixture.bad.orders.domain.Order;

public interface LeakingApi {
    Order leak();
}
