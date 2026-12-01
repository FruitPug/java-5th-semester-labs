package com.example.lab1.application.service;

import com.example.lab1.application.CategoryService;
import com.example.lab1.application.impl.ProductServiceImpl;
import com.example.lab1.domain.exception.CategoryNotFoundException;
import com.example.lab1.domain.exception.ProductNotFoundException;
import com.example.lab1.domain.model.Category;
import com.example.lab1.domain.model.Product;
import com.example.lab1.domain.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    private ProductServiceImpl productService;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryService categoryService;

    @BeforeEach
    void setUp() {
        productService = new ProductServiceImpl(productRepository, categoryService);
    }

    @Test
    void createProduct_ShouldResolveCategoryAndReturnSavedProduct() {
        Category category = new Category("Electronics");
        Product product = new Product("Cosmic Laser", "A powerful cosmic tool", BigDecimal.valueOf(199.99), category, 15);
        when(categoryService.getCategoryById(category.getId())).thenReturn(category);
        when(productRepository.save(product)).thenReturn(product);

        Product actual = productService.createProduct(product);

        assertSame(product, actual);
        assertSame(category, actual.getCategory());
        verify(categoryService).getCategoryById(category.getId());
        verify(productRepository).save(product);
    }

    @Test
    void createProduct_ShouldThrowCategoryNotFoundException_WhenCategoryDoesNotExist() {
        Category category = new Category("Electronics");
        Product product = new Product("Cosmic Laser", "A powerful cosmic tool", BigDecimal.valueOf(199.99), category, 15);
        when(categoryService.getCategoryById(category.getId())).thenThrow(new CategoryNotFoundException(category.getId()));

        CategoryNotFoundException exception = assertThrows(
                CategoryNotFoundException.class,
                () -> productService.createProduct(product)
        );

        assertTrue(exception.getMessage().contains(category.getId().toString()));
        verify(productRepository, never()).save(any());
    }

    @Test
    void getAllProducts_ShouldReturnRepositoryPage() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> products = new PageImpl<>(List.of(
                new Product("Cosmic Laser", "Description", BigDecimal.valueOf(199.99), new Category("Electronics"), 15)
        ));
        when(productRepository.findAll(pageable)).thenReturn(products);

        Page<Product> actual = productService.getAllProducts(pageable);

        assertSame(products, actual);
        verify(productRepository).findAll(pageable);
    }

    @Test
    void getProductById_ShouldReturnProduct() {
        Product product = new Product("Cosmic Laser", "A powerful cosmic tool", BigDecimal.valueOf(199.99), new Category("Electronics"), 15);
        when(productRepository.findById(product.getId())).thenReturn(Optional.of(product));

        Product actual = productService.getProductById(product.getId());

        assertSame(product, actual);
        verify(productRepository).findById(product.getId());
    }

    @Test
    void getProductById_ShouldThrowProductNotFoundException_WhenProductDoesNotExist() {
        UUID productId = UUID.randomUUID();
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        ProductNotFoundException exception = assertThrows(
                ProductNotFoundException.class,
                () -> productService.getProductById(productId)
        );

        assertTrue(exception.getMessage().contains(productId.toString()));
    }

    @Test
    void updateProduct_ShouldUpdateExistingProductAndResolveCategory() {
        Category currentCategory = new Category("Electronics");
        Category updatedCategory = new Category("Home appliances");
        Product existingProduct = new Product("Cosmic Laser", "A powerful cosmic tool", BigDecimal.valueOf(199.99), currentCategory, 15);
        Product updatedProduct = new Product("Galaxy Vacuum", "An updated description", BigDecimal.valueOf(299.99), updatedCategory, 20);
        when(productRepository.findById(existingProduct.getId())).thenReturn(Optional.of(existingProduct));
        when(categoryService.getCategoryById(updatedCategory.getId())).thenReturn(updatedCategory);
        when(productRepository.update(existingProduct)).thenReturn(existingProduct);

        Product actual = productService.updateProduct(updatedProduct, existingProduct.getId());

        assertSame(existingProduct, actual);
        assertEquals("Galaxy Vacuum", actual.getName());
        assertEquals("An updated description", actual.getDescription());
        assertEquals(BigDecimal.valueOf(299.99), actual.getPrice());
        assertSame(updatedCategory, actual.getCategory());
        assertEquals(20, actual.getQuantity());
        verify(categoryService).getCategoryById(updatedCategory.getId());
        verify(productRepository).update(existingProduct);
    }

    @Test
    void updateProduct_ShouldThrowProductNotFoundException_WhenProductDoesNotExist() {
        UUID productId = UUID.randomUUID();
        Product updatedProduct = new Product("Updated Name", "An updated description", BigDecimal.valueOf(299.99), new Category("Electronics"), 20);
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        ProductNotFoundException exception = assertThrows(
                ProductNotFoundException.class,
                () -> productService.updateProduct(updatedProduct, productId)
        );

        assertTrue(exception.getMessage().contains(productId.toString()));
        verifyNoInteractions(categoryService);
        verify(productRepository, never()).update(any());
    }

    @Test
    void updateProduct_ShouldThrowCategoryNotFoundException_WhenCategoryDoesNotExist() {
        Category currentCategory = new Category("Electronics");
        Category updatedCategory = new Category("Home appliances");
        Product existingProduct = new Product("Cosmic Laser", "A powerful cosmic tool", BigDecimal.valueOf(199.99), currentCategory, 15);
        Product updatedProduct = new Product("Galaxy Vacuum", "An updated description", BigDecimal.valueOf(299.99), updatedCategory, 20);
        when(productRepository.findById(existingProduct.getId())).thenReturn(Optional.of(existingProduct));
        when(categoryService.getCategoryById(updatedCategory.getId()))
                .thenThrow(new CategoryNotFoundException(updatedCategory.getId()));

        CategoryNotFoundException exception = assertThrows(
                CategoryNotFoundException.class,
                () -> productService.updateProduct(updatedProduct, existingProduct.getId())
        );

        assertTrue(exception.getMessage().contains(updatedCategory.getId().toString()));
        assertEquals("Cosmic Laser", existingProduct.getName());
        assertSame(currentCategory, existingProduct.getCategory());
        verify(productRepository, never()).update(any());
    }

    @Test
    void deleteProduct_ShouldDeleteExistingProduct() {
        Product product = new Product("Cosmic Laser", "A powerful cosmic tool", BigDecimal.valueOf(199.99), new Category("Electronics"), 15);
        when(productRepository.findById(product.getId())).thenReturn(Optional.of(product));

        assertDoesNotThrow(() -> productService.deleteProduct(product.getId()));

        verify(productRepository).deleteById(product.getId());
    }

    @Test
    void deleteProduct_ShouldThrowProductNotFoundException_WhenProductDoesNotExist() {
        UUID productId = UUID.randomUUID();
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        ProductNotFoundException exception = assertThrows(
                ProductNotFoundException.class,
                () -> productService.deleteProduct(productId)
        );

        assertTrue(exception.getMessage().contains(productId.toString()));
        verify(productRepository, never()).deleteById(any());
    }
}
