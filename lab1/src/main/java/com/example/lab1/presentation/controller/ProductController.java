package com.example.lab1.presentation.controller;

import com.example.lab1.application.dto.request.CreateProductRequest;
import com.example.lab1.application.dto.request.UpdateProductRequest;
import com.example.lab1.application.dto.response.ProductDto;
import com.example.lab1.application.CategoryService;
import com.example.lab1.application.ProductService;
import com.example.lab1.domain.model.Category;
import com.example.lab1.domain.model.Product;
import com.example.lab1.presentation.mapper.ProductPresentationMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final ProductPresentationMapper productMapper;

    @PostMapping
    public ResponseEntity<ProductDto> save(
            @Valid @RequestBody CreateProductRequest request
    ) {
        Category category = categoryService.getCategoryById(request.getCategoryId());
        Product product = productMapper.toDomain(request, category);
        Product createdProduct = productService.createProduct(product);
        return ResponseEntity.status(HttpStatus.CREATED).body(productMapper.toDto(createdProduct));
    }

    @GetMapping
    public ResponseEntity<Page<ProductDto>> getAll(Pageable pageable) {
        return ResponseEntity.ok(productService.getAllProducts(pageable).map(productMapper::toDto));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(productMapper.toDto(productService.getProductById(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductDto> update(
            @Valid @RequestBody UpdateProductRequest request,
            @PathVariable Long id
    ) {
        Category category = categoryService.getCategoryById(request.getCategoryId());
        Product product = productMapper.toDomain(request, category);
        return ResponseEntity.ok(productMapper.toDto(productService.updateProduct(product, id)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }
}
