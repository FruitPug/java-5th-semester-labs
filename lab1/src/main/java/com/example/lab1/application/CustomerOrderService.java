package com.example.lab1.application;

import com.example.lab1.domain.model.CustomerOrder;
import com.example.lab1.domain.model.MostPurchasedProduct;
import com.example.lab1.domain.model.OrderItem;

import java.util.List;

public interface CustomerOrderService {

    CustomerOrder createOrder(List<OrderItem> items);

    CustomerOrder getOrderById(Long id);

    CustomerOrder getOrderByNumber(String orderNumber);

    List<MostPurchasedProduct> getMostPurchasedProducts();
}
