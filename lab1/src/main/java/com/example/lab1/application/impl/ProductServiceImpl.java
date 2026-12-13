package com.example.lab1.application.impl;

import com.example.lab1.application.CategoryService;
import com.example.lab1.application.ProductService;
import com.example.lab1.domain.exception.ProductNotFoundException;
import com.example.lab1.domain.model.Category;
import com.example.lab1.domain.model.Product;
import com.example.lab1.domain.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryService categoryService;

    @Override
    @Transactional
    public Product createProduct(Product product) {
        Category category = categoryService.getCategoryById(product.getCategory().getId());
        product.setCategory(category);
        return productRepository.save(product);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Product> getAllProducts(Pageable pageable) {
        return productRepository.findAll(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Override
    @Transactional
    public Product updateProduct(Product updatedProduct, Long id) {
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
    @Transactional
    public void deleteProduct(Long id) {
        getProductById(id);
        productRepository.deleteById(id);
    }
}
