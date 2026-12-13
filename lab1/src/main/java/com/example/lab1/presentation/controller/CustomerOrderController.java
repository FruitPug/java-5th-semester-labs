package com.example.lab1.presentation.controller;

import com.example.lab1.application.dto.request.CreateOrderItemRequest;
import com.example.lab1.application.CustomerOrderService;
import com.example.lab1.application.ProductService;
import com.example.lab1.domain.model.CustomerOrder;
import com.example.lab1.domain.model.MostPurchasedProduct;
import com.example.lab1.domain.model.OrderItem;
import com.example.lab1.domain.model.Product;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class CustomerOrderController {

    private final CustomerOrderService customerOrderService;
    private final ProductService productService;

    @PostMapping
    public ResponseEntity<CustomerOrder> createOrder(
            @RequestBody @NotEmpty List<@Valid CreateOrderItemRequest> items
    ) {
        List<OrderItem> orderItems = items.stream()
                .map(item -> {
                    Product product = productService.getProductById(item.getProductId());
                    return new OrderItem(null, product, item.getQuantity(), product.getPrice());
                })
                .toList();
        CustomerOrder createdOrder = customerOrderService.createOrder(orderItems);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(createdOrder);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CustomerOrder> getOrderById(
            @PathVariable @Positive Long id
    ) {
        return ResponseEntity.ok(
                customerOrderService.getOrderById(id)
        );
    }

    @GetMapping("/number/{orderNumber}")
    public ResponseEntity<CustomerOrder> getOrderByNumber(
            @PathVariable @NotBlank String orderNumber
    ) {
        return ResponseEntity.ok(
                customerOrderService.getOrderByNumber(orderNumber)
        );
    }

    @GetMapping("/reports/most-purchased-products")
    public ResponseEntity<List<MostPurchasedProduct>> getMostPurchasedProducts() {
        return ResponseEntity.ok(
                customerOrderService.getMostPurchasedProducts()
        );
    }
}
