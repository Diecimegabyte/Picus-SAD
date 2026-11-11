package it.unina.picus.archfixture.bad.orders.api;

import it.unina.picus.archfixture.bad.orders.domain.Order;

public interface LeakingApi {
    Order leak();
}
