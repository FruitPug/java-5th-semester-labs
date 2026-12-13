package com.example.lab1.application.impl;

import com.example.lab1.domain.exception.CategoryNotFoundException;
import com.example.lab1.domain.model.Category;
import com.example.lab1.domain.repository.CategoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    @Test
    void createCategory_ShouldSaveAndReturnDomainCategory() {
        Category category = new Category(null, "Electronics");
        Category savedCategory = new Category(1L, "Electronics");
        when(categoryRepository.save(category)).thenReturn(savedCategory);

        assertSame(savedCategory, categoryService.createCategory(category));
        verify(categoryRepository).save(category);
    }

    @Test
    void getCategoryById_ShouldReturnFoundCategory() {
        Category category = new Category(1L, "Electronics");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));

        assertSame(category, categoryService.getCategoryById(1L));
        verify(categoryRepository).findById(1L);
    }

    @Test
    void getCategoryById_ShouldThrowWhenCategoryDoesNotExist() {
        when(categoryRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(CategoryNotFoundException.class, () -> categoryService.getCategoryById(42L));
        verify(categoryRepository).findById(42L);
    }
}
