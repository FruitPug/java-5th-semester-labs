package com.example.lab1.application.impl;

import com.example.lab1.application.CustomerOrderService;
import com.example.lab1.application.ProductService;
import com.example.lab1.domain.exception.OrderNotFoundException;
import com.example.lab1.domain.model.CustomerOrder;
import com.example.lab1.domain.model.MostPurchasedProduct;
import com.example.lab1.domain.model.OrderItem;
import com.example.lab1.domain.model.OrderStatus;
import com.example.lab1.domain.model.Product;
import com.example.lab1.domain.repository.CustomerOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CustomerOrderServiceImpl implements CustomerOrderService {

    private final CustomerOrderRepository customerOrderRepository;
    private final ProductService productService;

    @Override
    @Transactional
    public CustomerOrder createOrder(List<OrderItem> requestedItems) {
        List<OrderItem> items = new ArrayList<>();

        for (OrderItem requestedItem : requestedItems) {
            Product product = productService.getProductById(requestedItem.getProduct().getId());
            items.add(new OrderItem(
                    null,
                    product,
                    requestedItem.getQuantity(),
                    product.getPrice()
            ));
        }

        CustomerOrder order = new CustomerOrder(
                null,
                generateOrderNumber(),
                LocalDateTime.now(),
                OrderStatus.PENDING,
                items
        );

        return customerOrderRepository.save(order);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerOrder getOrderById(Long id) {
        return customerOrderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerOrder getOrderByNumber(String orderNumber) {
        return customerOrderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new OrderNotFoundException(orderNumber));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MostPurchasedProduct> getMostPurchasedProducts() {
        return customerOrderRepository.findMostPurchasedProducts();
    }

    private String generateOrderNumber() {
        return "ORD-" + UUID.randomUUID().toString().toUpperCase();
    }
}
