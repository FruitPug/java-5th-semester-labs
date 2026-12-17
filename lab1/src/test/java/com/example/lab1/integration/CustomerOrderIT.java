package com.example.lab1.integration;

import com.example.lab1.domain.model.OrderStatus;
import com.example.lab1.domain.model.Category;
import com.example.lab1.domain.model.OrderItem;
import com.example.lab1.domain.model.Product;
import com.example.lab1.infrastructure.persistence.entity.CategoryEntity;
import com.example.lab1.infrastructure.persistence.entity.CustomerOrderEntity;
import com.example.lab1.infrastructure.persistence.entity.OrderItemEntity;
import com.example.lab1.infrastructure.persistence.entity.ProductEntity;
import com.example.lab1.infrastructure.persistence.repository.JpaCustomerOrderRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import com.example.lab1.infrastructure.security.SecurityConfig;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(authorities = SecurityConfig.WRITE_AUTHORITY)
class CustomerOrderIT extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JpaCustomerOrderRepository orders;

    @Test
    void createsOrderItemWithValidValues() {
        Product product = new Product(
                1L,
                "Order test product",
                "Test product",
                new BigDecimal("12.50"),
                new Category(1L, "Order test category"),
                10
        );

        OrderItem item = new OrderItem(2L, product, 3, new BigDecimal("12.50"));

        assertThat(item.getId()).isEqualTo(2L);
        assertThat(item.getProduct()).isSameAs(product);
        assertThat(item.getQuantity()).isEqualTo(3);
        assertThat(item.getUnitPrice()).isEqualByComparingTo("12.50");
    }

    @Test
    void rejectsNullOrNonPositiveOrderItemQuantity() {
        Product product = domainProduct();

        assertThatIllegalArgumentException().isThrownBy(
                () -> new OrderItem(1L, product, 0, new BigDecimal("12.50"))
        );
        assertThatIllegalArgumentException().isThrownBy(
                () -> new OrderItem(1L, product, -1, new BigDecimal("12.50"))
        );
    }

    @Test
    void rejectsNullOrNonPositiveOrderItemPrice() {
        Product product = domainProduct();

        assertThatIllegalArgumentException().isThrownBy(
                () -> new OrderItem(1L, product, 1, null)
        );
        assertThatIllegalArgumentException().isThrownBy(
                () -> new OrderItem(1L, product, 1, BigDecimal.ZERO)
        );
        assertThatIllegalArgumentException().isThrownBy(
                () -> new OrderItem(1L, product, 1, new BigDecimal("-0.01"))
        );
    }

    @Test
    void createsAndRetrievesOrderWithMultiplePersistedItems() throws Exception {
        ProductEntity firstProduct = createProduct();
        ProductEntity secondProduct = createProduct(
                firstProduct.getCategory(),
                "Second order test product",
                new BigDecimal("18.75")
        );

        String response = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(items(firstProduct.getId(), secondProduct.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].product.id").value(firstProduct.getId()))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].unitPrice").value(12.50))
                .andExpect(jsonPath("$.items[1].product.id").value(secondProduct.getId()))
                .andExpect(jsonPath("$.items[1].quantity").value(3))
                .andExpect(jsonPath("$.items[1].unitPrice").value(18.75))
                .andReturn().getResponse().getContentAsString();

        long orderId = objectMapper.readTree(response).get("id").asLong();
        firstProduct.setPrice(new BigDecimal("20.00"));
        secondProduct.setPrice(new BigDecimal("30.00"));
        entityManager.flush();
        entityManager.clear();

        CustomerOrderEntity saved = orders.findById(orderId).orElseThrow();
        assertThat(saved.getItems()).hasSize(2);

        OrderItemEntity savedFirst = saved.getItems().stream()
                .filter(item -> item.getProduct().getId().equals(firstProduct.getId()))
                .findFirst().orElseThrow();
        assertThat(savedFirst.getQuantity()).isEqualTo(2);
        assertThat(savedFirst.getUnitPrice()).isEqualByComparingTo("12.50");

        OrderItemEntity savedSecond = saved.getItems().stream()
                .filter(item -> item.getProduct().getId().equals(secondProduct.getId()))
                .findFirst().orElseThrow();
        assertThat(savedSecond.getQuantity()).isEqualTo(3);
        assertThat(savedSecond.getUnitPrice()).isEqualByComparingTo("18.75");

        mockMvc.perform(get("/api/orders/{id}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].product.id").value(firstProduct.getId()))
                .andExpect(jsonPath("$.items[1].product.id").value(secondProduct.getId()));
    }

    @Test
    void createsAndRetrievesOrderWithPersistedPriceSnapshot() throws Exception {
        ProductEntity product = createProduct();
        Long productId = product.getId();

        String response = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(items(productId, 2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderNumber").isString())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.items[0].product.id").value(productId))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].unitPrice").value(12.50))
                .andReturn().getResponse().getContentAsString();

        JsonNode created = objectMapper.readTree(response);
        long orderId = created.get("id").asLong();
        String orderNumber = created.get("orderNumber").asString();
        assertThat(orderNumber).startsWith("ORD-");
        String uuid = orderNumber.substring(4);
        assertThat(UUID.fromString(uuid).toString().toUpperCase()).isEqualTo(uuid);
        product.setPrice(new BigDecimal("20.00"));
        entityManager.flush();
        entityManager.clear();

        CustomerOrderEntity saved = orders.findById(orderId).orElseThrow();
        assertThat(saved.getOrderNumber()).isEqualTo(orderNumber);
        assertThat(saved.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(saved.getItems()).hasSize(1);
        assertThat(saved.getItems().getFirst().getUnitPrice()).isEqualByComparingTo("12.50");
        assertThat(saved.getItems().getFirst().getProduct().getId()).isEqualTo(productId);

        mockMvc.perform(get("/api/orders/{id}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderNumber").value(orderNumber))
                .andExpect(jsonPath("$.items[0].unitPrice").value(12.50));
        mockMvc.perform(get("/api/orders/number/{orderNumber}", orderNumber))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId))
                .andExpect(jsonPath("$.items[0].quantity").value(2));
    }

    @Test
    void createsMultipleOrdersWithDistinctGeneratedNumbers() throws Exception {
        Long productId = createProduct().getId();
        String firstResponse = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON).content(items(productId, 1)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String secondResponse = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON).content(items(productId, 1)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();

        String firstNumber = objectMapper.readTree(firstResponse).get("orderNumber").asString();
        String secondNumber = objectMapper.readTree(secondResponse).get("orderNumber").asString();
        assertThat(firstNumber).isNotEqualTo(secondNumber);

        entityManager.flush();
        assertThat(orders.findByOrderNumber(firstNumber)).isPresent();
        assertThat(orders.findByOrderNumber(secondNumber)).isPresent();
    }

    @Test
    void rejectsMissingProductWithoutPersistingOrder() throws Exception {
        Long productId = createProduct().getId();
        long countBefore = orders.count();
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"productId\":" + productId + ",\"quantity\":1},"
                                + "{\"productId\":999999999,\"quantity\":1}]"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Product not found"));

        assertThat(orders.count()).isEqualTo(countBefore);
    }

    @Test
    void rejectsInvalidOrderItems() throws Exception {
        Long productId = createProduct().getId();
        long countBefore = orders.count();
        for (String body : new String[]{"[]", items(productId, 0), "[{\"quantity\":1}]"}) {
            mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        assertThat(orders.count()).isEqualTo(countBefore);
    }

    @Test
    void missingOrderIdReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/orders/{id}", 999999999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingOrderNumberReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/orders/number/{orderNumber}", "unknown-order"))
                .andExpect(status().isNotFound());
    }

    @Test
    void persistsAndRemovesOrderItemsThroughEntityRelationship() {
        ProductEntity product = createProduct();
        CustomerOrderEntity order = new CustomerOrderEntity();
        order.setOrderNumber("entity-order");
        order.setStatus(OrderStatus.PENDING);
        OrderItemEntity item = new OrderItemEntity();
        item.setProduct(product);
        item.setQuantity(1);
        item.setUnitPrice(product.getPrice());

        assertThatIllegalArgumentException().isThrownBy(() -> order.addItem(null));
        order.addItem(item);
        order.addItem(item);
        assertThat(order.getItems()).hasSize(1);
        assertThat(item.getOrder()).isSameAs(order);
        entityManager.persist(order);
        entityManager.flush();
        Long orderId = order.getId();
        Long itemId = item.getId();
        assertThat(order.getCreatedAt()).isNotNull();
        entityManager.clear();

        CustomerOrderEntity saved = orders.findById(orderId).orElseThrow();
        assertThat(saved.getItems()).hasSize(1);
        OrderItemEntity savedItem = saved.getItems().getFirst();
        saved.removeItem(savedItem);
        assertThat(savedItem.getOrder()).isNull();
        entityManager.flush();
        entityManager.clear();
        assertThat(entityManager.find(OrderItemEntity.class, itemId)).isNull();
    }

    private ProductEntity createProduct() {
        CategoryEntity category = new CategoryEntity();
        category.setName("Order test category");
        entityManager.persist(category);
        return createProduct(category, "Order test product", new BigDecimal("12.50"));
    }

    private ProductEntity createProduct(CategoryEntity category, String name, BigDecimal price) {
        ProductEntity product = new ProductEntity();
        product.setName(name);
        product.setDescription("Test product");
        product.setPrice(price);
        product.setQuantity(10);
        product.setCategory(category);
        entityManager.persist(product);
        entityManager.flush();
        return product;
    }

    private Product domainProduct() {
        return new Product(
                1L,
                "Order test product",
                "Test product",
                new BigDecimal("12.50"),
                new Category(1L, "Order test category"),
                10
        );
    }

    private String items(Long productId, int quantity) {
        return "[{\"productId\":" + productId + ",\"quantity\":" + quantity + "}]";
    }

    private String items(Long firstProductId, Long secondProductId) {
        return "[{\"productId\":" + firstProductId + ",\"quantity\":" + 2 + "},"
                + "{\"productId\":" + secondProductId + ",\"quantity\":" + 3 + "}]";
    }
}