package com.example.lab1.application;

import com.example.lab1.domain.model.Category;

public interface CategoryService {

    Category createCategory(Category category);

    Category getCategoryById(Long id);
}
