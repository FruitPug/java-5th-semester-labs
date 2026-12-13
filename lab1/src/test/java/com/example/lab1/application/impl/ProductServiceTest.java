package com.example.lab1.application.impl;

import com.example.lab1.application.CategoryService;
import com.example.lab1.domain.exception.ProductNotFoundException;
import com.example.lab1.domain.model.Category;
import com.example.lab1.domain.model.Product;
import com.example.lab1.domain.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryService categoryService;

    @InjectMocks
    private ProductServiceImpl productService;

    @Test
    void createProduct_ShouldResolveCategoryAndSaveDomainProduct() {
        Category suppliedCategory = new Category(1L, "Untrusted category instance");
        Category persistedCategory = new Category(1L, "Electronics");
        Product product = product(null, "Cosmic Laser", "Description", "199.99", suppliedCategory, 15);
        Product savedProduct = product(2L, "Cosmic Laser", "Description", "199.99", persistedCategory, 15);
        when(categoryService.getCategoryById(1L)).thenReturn(persistedCategory);
        when(productRepository.save(product)).thenReturn(savedProduct);

        assertSame(savedProduct, productService.createProduct(product));
        assertSame(persistedCategory, product.getCategory());
        verify(categoryService).getCategoryById(1L);
        verify(productRepository).save(product);
    }

    @Test
    void getAllProducts_ShouldReturnRepositoryPage() {
        PageRequest pageable = PageRequest.of(0, 10);
        Page<Product> products = new PageImpl<>(List.of(product(1L, "Laser", "Description", "10.00",
                new Category(1L, "Electronics"), 2)));
        when(productRepository.findAll(pageable)).thenReturn(products);

        assertSame(products, productService.getAllProducts(pageable));
        verify(productRepository).findAll(pageable);
    }

    @Test
    void getProductById_ShouldReturnFoundProduct() {
        Product product = product(1L, "Laser", "Description", "10.00", new Category(1L, "Electronics"), 2);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertSame(product, productService.getProductById(1L));
    }

    @Test
    void getProductById_ShouldThrowWhenProductDoesNotExist() {
        when(productRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> productService.getProductById(42L));
    }

    @Test
    void updateProduct_ShouldKeepIdAndApplyNewDetails() {
        Category oldCategory = new Category(1L, "Electronics");
        Category newCategory = new Category(2L, "Gadgets");
        Product existing = product(10L, "Old name", "Old description", "10.00", oldCategory, 2);
        Product updates = product(null, "New name", "New description", "25.50",
                new Category(2L, "Untrusted category instance"), 7);
        when(productRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(categoryService.getCategoryById(2L)).thenReturn(newCategory);
        when(productRepository.update(existing)).thenReturn(existing);

        Product result = productService.updateProduct(updates, 10L);

        assertSame(existing, result);
        assertEquals(10L, result.getId());
        assertEquals("New name", result.getName());
        assertEquals("New description", result.getDescription());
        assertEquals(new BigDecimal("25.50"), result.getPrice());
        assertSame(newCategory, result.getCategory());
        assertEquals(7, result.getQuantity());
        verify(productRepository).update(existing);
    }

    @Test
    void updateProduct_ShouldNotResolveCategoryWhenProductIsMissing() {
        when(productRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class,
                () -> productService.updateProduct(product(null, "New name", "Description", "10.00",
                        new Category(2L, "Gadgets"), 1), 10L));
    }

    @Test
    void deleteProduct_ShouldDeleteExistingProduct() {
        Product product = product(1L, "Laser", "Description", "10.00", new Category(1L, "Electronics"), 2);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        doNothing().when(productRepository).deleteById(1L);

        productService.deleteProduct(1L);

        verify(productRepository).deleteById(1L);
    }

    @Test
    void deleteProduct_ShouldThrowWhenProductDoesNotExist() {
        when(productRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> productService.deleteProduct(42L));
    }

    private static Product product(Long id, String name, String description, String price, Category category, int quantity) {
        return new Product(id, name, description, new BigDecimal(price), category, quantity);
    }
}
