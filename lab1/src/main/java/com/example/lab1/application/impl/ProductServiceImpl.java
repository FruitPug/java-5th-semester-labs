package com.example.lab1.application.impl;

import com.example.lab1.application.CategoryService;
import com.example.lab1.application.ProductService;
import com.example.lab1.domain.model.Category;
import com.example.lab1.domain.model.Product;
import com.example.lab1.domain.repository.ProductRepository;
import com.example.lab1.domain.exception.ProductNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryService categoryService;

    @Override
    public Product createProduct(Product product) {
        Category category = categoryService.getCategoryById(product.getCategory().getId());

        product.setCategory(category);

        return productRepository.save(product);
    }

    @Override
    public Page<Product> getAllProducts(Pageable pageable) {
        return productRepository.findAll(pageable);
    }

    @Override
    public Product getProductById(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Override
    public Product updateProduct(Product updatedProduct, UUID id) {
        Product existingProduct = getProductById(id);

        Category category = categoryService.getCategoryById(updatedProduct.getCategory().getId());

        existingProduct.updateDetails(
                updatedProduct.getName(),
                updatedProduct.getDescription(),
                updatedProduct.getPrice(),
                category,
                updatedProduct.getQuantity()
        );

        return productRepository.update(existingProduct);
    }

    @Override
    public void deleteProduct(UUID id) {
        getProductById(id);
        productRepository.deleteById(id);
    }
}
