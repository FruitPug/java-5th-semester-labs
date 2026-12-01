package com.example.lab1.application;

import com.example.lab1.domain.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface ProductService {

    Product createProduct(Product product);

    Page<Product> getAllProducts(Pageable pageable);

    Product getProductById(UUID id);

    Product updateProduct(Product updatedProduct, UUID id);

    void deleteProduct(UUID id);
}
