package com.example.lab1.application.impl;

import com.example.lab1.application.ProductService;
import com.example.lab1.domain.exception.OrderNotFoundException;
import com.example.lab1.domain.exception.ProductNotFoundException;
import com.example.lab1.domain.model.Category;
import com.example.lab1.domain.model.CustomerOrder;
import com.example.lab1.domain.model.MostPurchasedProduct;
import com.example.lab1.domain.model.OrderItem;
import com.example.lab1.domain.model.OrderStatus;
import com.example.lab1.domain.model.Product;
import com.example.lab1.domain.repository.CustomerOrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerOrderServiceTest {

    @Mock
    private CustomerOrderRepository customerOrderRepository;

    @Mock
    private ProductService productService;

    @InjectMocks
    private CustomerOrderServiceImpl customerOrderService;

    @Test
    void createOrder_ShouldResolveProductsAndPersistPriceSnapshots() {
        Product suppliedProduct = product(1L, "Laser", "12.00");
        Product currentProduct = product(1L, "Laser", "15.00");
        when(productService.getProductById(1L)).thenReturn(currentProduct);
        when(customerOrderRepository.save(any(CustomerOrder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        List<OrderItem> requestedItems = List.of(new OrderItem(null, suppliedProduct, 2, new BigDecimal("12.00")));
        LocalDateTime before = LocalDateTime.now();

        CustomerOrder result = customerOrderService.createOrder(requestedItems);

        LocalDateTime after = LocalDateTime.now();
        ArgumentCaptor<CustomerOrder> captor = ArgumentCaptor.forClass(CustomerOrder.class);
        verify(customerOrderRepository).save(captor.capture());
        assertSame(captor.getValue(), result);
        assertNull(result.getId());
        assertTrue(result.getOrderNumber().startsWith("ORD-"));
        String generatedId = result.getOrderNumber().substring(4);
        assertEquals(UUID.fromString(generatedId).toString().toUpperCase(), generatedId);
        assertEquals(OrderStatus.PENDING, result.getStatus());
        assertFalse(result.getCreatedAt().isBefore(before));
        assertFalse(result.getCreatedAt().isAfter(after));
        assertEquals(1, result.getItems().size());
        assertNull(result.getItems().getFirst().getId());
        assertSame(currentProduct, result.getItems().getFirst().getProduct());
        assertEquals(2, result.getItems().getFirst().getQuantity());
        assertEquals(new BigDecimal("15.00"), result.getItems().getFirst().getUnitPrice());
        verify(productService).getProductById(1L);
    }

    @Test
    void createOrder_ShouldGenerateDifferentOrderNumbers() {
        Product product = product(1L, "Laser", "12.50");
        when(productService.getProductById(1L)).thenReturn(product);
        when(customerOrderRepository.save(any(CustomerOrder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        List<OrderItem> items = List.of(new OrderItem(null, product, 1, product.getPrice()));

        CustomerOrder first = customerOrderService.createOrder(items);
        CustomerOrder second = customerOrderService.createOrder(items);

        assertNotEquals(first.getOrderNumber(), second.getOrderNumber());
    }

    @Test
    void createOrder_ShouldNotSaveWhenProductIsMissing() {
        Product suppliedProduct = product(42L, "Missing", "12.00");
        when(productService.getProductById(42L)).thenThrow(new ProductNotFoundException(42L));

        assertThrows(ProductNotFoundException.class,
                () -> customerOrderService.createOrder(List.of(new OrderItem(null, suppliedProduct, 1, suppliedProduct.getPrice()))));
        verify(customerOrderRepository, never()).save(any());
    }

    @Test
    void createOrder_ShouldNotSaveAnEmptyOrder() {
        assertThrows(IllegalArgumentException.class, () -> customerOrderService.createOrder(List.of()));
        verify(customerOrderRepository, never()).save(any());
    }

    @Test
    void getOrderById_ShouldReturnFoundOrder() {
        CustomerOrder order = order();
        when(customerOrderRepository.findById(1L)).thenReturn(Optional.of(order));

        assertSame(order, customerOrderService.getOrderById(1L));
    }

    @Test
    void getOrderById_ShouldThrowWhenMissing() {
        when(customerOrderRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class, () -> customerOrderService.getOrderById(42L));
    }

    @Test
    void getOrderByNumber_ShouldReturnFoundOrder() {
        CustomerOrder order = order();
        when(customerOrderRepository.findByOrderNumber("ORD-1")).thenReturn(Optional.of(order));

        assertSame(order, customerOrderService.getOrderByNumber("ORD-1"));
    }

    @Test
    void getOrderByNumber_ShouldThrowWhenMissing() {
        when(customerOrderRepository.findByOrderNumber("missing")).thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class, () -> customerOrderService.getOrderByNumber("missing"));
    }

    @Test
    void getMostPurchasedProducts_ShouldReturnRepositoryResults() {
        List<MostPurchasedProduct> report = List.of();
        when(customerOrderRepository.findMostPurchasedProducts()).thenReturn(report);

        assertSame(report, customerOrderService.getMostPurchasedProducts());
        verify(customerOrderRepository).findMostPurchasedProducts();
    }

    private static Product product(Long id, String name, String price) {
        return new Product(id, name, "Description", new BigDecimal(price), new Category(1L, "Electronics"), 10);
    }

    private static CustomerOrder order() {
        Product product = product(1L, "Laser", "12.50");
        return new CustomerOrder(1L, "ORD-1", LocalDateTime.now(), OrderStatus.PENDING,
                List.of(new OrderItem(1L, product, 1, product.getPrice())));
    }
}
