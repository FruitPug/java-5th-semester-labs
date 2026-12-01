package com.example.lab1.presentation.controller;

import com.example.lab1.application.dto.request.CreateProductRequest;
import com.example.lab1.application.dto.request.UpdateProductRequest;
import com.example.lab1.application.dto.response.ProductDto;
import com.example.lab1.application.impl.CategoryServiceImpl;
import com.example.lab1.application.impl.ProductServiceImpl;
import com.example.lab1.domain.model.Category;
import com.example.lab1.domain.model.Product;
import com.example.lab1.presentation.mapper.ProductMapper;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductServiceImpl productService;
    private final CategoryServiceImpl categoryService;
    private final ProductMapper productMapper;

    public ProductController(ProductServiceImpl productService, CategoryServiceImpl categoryService, ProductMapper productMapper) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.productMapper = productMapper;
    }

    @PostMapping
    public ResponseEntity<ProductDto> save(
            @Valid @RequestBody CreateProductRequest request
    ) {
        Category category = categoryService.getCategoryById(request.getCategoryId());

        Product product = productMapper.toDomain(request, category);
        Product createdProduct = productService.createProduct(product);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productMapper.toDto(createdProduct));
    }

    @GetMapping
    public ResponseEntity<Page<ProductDto>> getAll(Pageable pageable) {
        return ResponseEntity.ok(
                productService.getAllProducts(pageable)
                        .map(productMapper::toDto));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductDto> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(
                productMapper.toDto(
                        productService.getProductById(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductDto> update(
            @Valid @RequestBody UpdateProductRequest request,
            @PathVariable UUID id
    ) {
        Category category = categoryService.getCategoryById(request.getCategoryId());

        Product updatedProduct = productMapper.toDomain(request, category);

        Product result = productService.updateProduct(updatedProduct, id);

        return ResponseEntity.ok(productMapper.toDto(result));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@PathVariable UUID id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }
}
