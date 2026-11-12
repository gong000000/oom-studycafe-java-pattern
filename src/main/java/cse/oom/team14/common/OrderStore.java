package cse.oom.team14.common;

import cse.oom.team14.order.model.Order;
import java.io.IOException;
import java.util.List;

public interface OrderStore {
    void saveOrders(List<Order> orders) throws IOException;
    List<Order> loadOrders() throws IOException, ClassNotFoundException;
}
