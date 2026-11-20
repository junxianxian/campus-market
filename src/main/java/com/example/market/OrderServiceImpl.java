package com.example.market;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import java.util.List;

@Service
public class OrderServiceImpl implements OrderService {

    private final OrderMapper orderMapper;
    private final ProductMapper productMapper;

    public OrderServiceImpl(OrderMapper orderMapper, ProductMapper productMapper) {
        this.orderMapper = orderMapper;
        this.productMapper = productMapper;
    }

    @Override
    @Transactional
    public Integer buy(Order order) {
        // ① 查商品：拿价格，顺便确认它存在
        Product product = productMapper.findById(order.getProductId());
        if (product == null) {
            throw new IllegalArgumentException("商品不存在");
        }

        // ② 业务规则：不能买自己的东西
        if (product.getSellerId().equals(order.getBuyerId())) {
            throw new IllegalArgumentException("不能购买自己的商品");
        }

        // ③ 价格从商品表取，不信客户端
        order.setMoney(product.getMoney());
        order.setCreatedAt(LocalDateTime.now());

        // ④ 抢：条件更新，抢不到就抛异常
        if (productMapper.markSold(order.getProductId()) == 0) {
            throw new IllegalArgumentException("商品已售出");
        }

        // ⑤ 记账
        orderMapper.insert(order);
        return order.getId();
    }

    @Override
    public OrderDetail findDetail(Integer id, Integer buyerId) {
        return orderMapper.findDetailById(id, buyerId);
    }

    @Override
    public List<OrderDetail> listByBuyer(Integer buyerId) {
        return orderMapper.findByBuyerId(buyerId);
    }
}