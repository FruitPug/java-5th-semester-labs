package com.example.lab1.application;

import com.example.lab1.domain.model.Category;

import java.util.UUID;

public interface CategoryService {
    Category createCategory(Category category);
    Category getCategoryById(UUID id);
}
