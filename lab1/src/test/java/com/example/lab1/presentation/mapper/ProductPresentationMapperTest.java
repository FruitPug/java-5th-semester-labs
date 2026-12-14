package com.example.lab1.presentation.mapper;

import com.example.lab1.application.dto.request.CreateProductRequest;
import com.example.lab1.application.dto.request.UpdateProductRequest;
import com.example.lab1.application.dto.response.ProductDto;
import com.example.lab1.domain.model.Category;
import com.example.lab1.domain.model.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ProductPresentationMapperTest {

    private final ProductPresentationMapper productMapper = new ProductPresentationMapperImpl();

    @Test
    void toDto_ShouldMapDomainProduct() {
        Category category = new Category(1L, "Electronics");
        Product product = new Product(2L, "Cosmic Laser", "Description", new BigDecimal("199.99"), category, 15);

        ProductDto dto = productMapper.toDto(product);

        assertEquals(product.getId(), dto.getId());
        assertEquals(product.getName(), dto.getName());
        assertEquals(product.getDescription(), dto.getDescription());
        assertEquals(product.getPrice(), dto.getPrice());
        assertEquals(category.getId(), dto.getCategoryId());
        assertEquals(product.getQuantity(), dto.getQuantity());
    }

    @Test
    void toDomain_FromCreateRequest_ShouldMapFieldsAndIgnoreId() {
        Category category = new Category(1L, "Electronics");
        CreateProductRequest request = createRequest(category.getId());

        Product product = productMapper.toDomain(request, category);

        assertNull(product.getId());
        assertEquals(request.getName(), product.getName());
        assertEquals(request.getDescription(), product.getDescription());
        assertEquals(request.getPrice(), product.getPrice());
        assertEquals(category, product.getCategory());
        assertEquals(request.getQuantity(), product.getQuantity());
    }

    @Test
    void toDomain_FromUpdateRequest_ShouldBuildUpdatesWithoutExistingId() {
        Category category = new Category(2L, "Gadgets");
        UpdateProductRequest request = new UpdateProductRequest();
        request.setName("Updated Laser");
        request.setDescription("Updated description");
        request.setPrice(new BigDecimal("299.99"));
        request.setCategoryId(category.getId());
        request.setQuantity(20);

        Product product = productMapper.toDomain(request, category);

        assertNull(product.getId());
        assertEquals(request.getName(), product.getName());
        assertEquals(request.getDescription(), product.getDescription());
        assertEquals(request.getPrice(), product.getPrice());
        assertEquals(category, product.getCategory());
        assertEquals(request.getQuantity(), product.getQuantity());
    }

    private static CreateProductRequest createRequest(Long categoryId) {
        CreateProductRequest request = new CreateProductRequest();
        request.setName("Cosmic Laser");
        request.setDescription("Description");
        request.setPrice(new BigDecimal("199.99"));
        request.setCategoryId(categoryId);
        request.setQuantity(15);
        return request;
    }
}
