package com.example.market;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/orders")
    public Integer buy(@Valid @RequestBody Order order, HttpServletRequest request) {
        Integer buyerId = (Integer) request.getAttribute("userId");
        order.setBuyerId(buyerId);
        return orderService.buy(order);
    }

    @GetMapping("/orders/{id}")
    public OrderDetail findDetail(@PathVariable Integer id, HttpServletRequest request) {
        Integer buyerId = (Integer) request.getAttribute("userId");
        OrderDetail detail = orderService.findDetail(id, buyerId);
        if (detail == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "订单不存在");
        }
        return detail;
    }

    @GetMapping("/orders")
    public List<OrderDetail> listByBuyer(HttpServletRequest request) {
        Integer buyerId = (Integer) request.getAttribute("userId");
        return orderService.listByBuyer(buyerId);
    }
}