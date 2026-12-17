package com.example.lab1.presentation.controller;

import com.example.lab1.application.CustomerOrderService;
import com.example.lab1.application.ProductService;
import com.example.lab1.domain.exception.OrderNotFoundException;
import com.example.lab1.domain.model.Category;
import com.example.lab1.domain.model.CustomerOrder;
import com.example.lab1.domain.model.OrderItem;
import com.example.lab1.domain.model.OrderStatus;
import com.example.lab1.domain.model.Product;
import com.example.lab1.presentation.exceptionHandler.GlobalExceptionHandler;
import com.example.lab1.infrastructure.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerOrderController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
@WithMockUser(authorities = SecurityConfig.WRITE_AUTHORITY)
class CustomerOrderControllerHttpTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean(name = "jwtDecoderByJwkKeySetUri")
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private CustomerOrderService customerOrderService;

    @MockitoBean
    private ProductService productService;

    @Test
    void createOrder_ShouldResolveProductAndReturnDomainOrder() throws Exception {
        Product product = new Product(1L, "Laser", "Description", new BigDecimal("12.50"),
                new Category(1L, "Electronics"), 10);
        CustomerOrder order = new CustomerOrder(1L, "ORD-1", LocalDateTime.now(), OrderStatus.PENDING,
                List.of(new OrderItem(1L, product, 2, new BigDecimal("12.50"))));
        when(productService.getProductById(1L)).thenReturn(product);
        when(customerOrderService.createOrder(anyList())).thenReturn(order);

        mockMvc.perform(post("/api/orders")
                        .contentType("application/json")
                        .content("[{\"productId\":1,\"quantity\":2}]"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderNumber").value("ORD-1"))
                .andExpect(jsonPath("$.items[0].product.id").value(1))
                .andExpect(jsonPath("$.items[0].unitPrice").value(12.50));

        verify(productService).getProductById(1L);
        verify(customerOrderService).createOrder(anyList());
    }

    @Test
    void createOrder_ShouldRejectEmptyList() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType("application/json")
                        .content("[]"))
                .andExpect(status().isBadRequest());

        verify(customerOrderService, never()).createOrder(anyList());
    }

    @Test
    void getOrderById_ShouldReturnNotFoundProblem() throws Exception {
        when(customerOrderService.getOrderById(42L)).thenThrow(new OrderNotFoundException(42L));

        mockMvc.perform(get("/api/orders/{id}", 42L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Order not found"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getOrderById_ShouldRejectNonPositiveId() throws Exception {
        mockMvc.perform(get("/api/orders/{id}", 0L))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"));
    }
}
