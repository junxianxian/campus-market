package com.example.market;

import java.util.List;

    public interface OrderService {
        Integer buy(Order order);

        OrderDetail findDetail(Integer id, Integer buyerId);

        List<OrderDetail> listByBuyer(Integer buyerId);
    }