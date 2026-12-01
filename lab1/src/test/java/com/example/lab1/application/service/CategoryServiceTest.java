package com.example.lab1.application.service;

import com.example.lab1.application.impl.CategoryServiceImpl;
import com.example.lab1.domain.exception.CategoryNotFoundException;
import com.example.lab1.domain.model.Category;
import com.example.lab1.domain.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class CategoryServiceTest {

    private CategoryServiceImpl categoryService;

    @Mock
    private CategoryRepository categoryRepository;

    @BeforeEach
    public void setUp() {
        categoryService = new CategoryServiceImpl(categoryRepository);
    }

    @Test
    void createCategory_ShouldReturnSavedCategory() {
        Category category = new Category("Electronics");
        when(categoryRepository.save(category)).thenReturn(category);

        Category actual = categoryService.createCategory(category);

        assertSame(category, actual);
        assertEquals("Electronics", actual.getName());
        verify(categoryRepository).save(category);
    }

    @Test
    void getCategoryById_ShouldReturnCategory() {
        Category category = new Category("Electronics");
        when(categoryRepository.findById(category.getId())).thenReturn(Optional.of(category));

        Category actual = categoryService.getCategoryById(category.getId());

        assertSame(category, actual);
        assertEquals("Electronics", actual.getName());
    }

    @Test
    void getCategoryById_ShouldThrowCategoryNotFoundException_WhenCategoryDoesNotExist() {
        UUID randomUUID = UUID.randomUUID();
        when(categoryRepository.findById(randomUUID)).thenReturn(Optional.empty());

        CategoryNotFoundException exception = assertThrows(
                CategoryNotFoundException.class,
                () -> categoryService.getCategoryById(randomUUID)
        );

        assertTrue(exception.getMessage().contains(randomUUID.toString()));
    }
}
