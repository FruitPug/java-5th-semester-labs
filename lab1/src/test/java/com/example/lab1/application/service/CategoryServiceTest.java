package com.example.lab1.application.service;

import com.example.lab1.application.dto.request.CreateCategoryRequest;
import com.example.lab1.application.dto.response.CategoryDto;
import com.example.lab1.application.mapper.CategoryMapper;
import com.example.lab1.domain.model.Category;
import com.example.lab1.domain.repository.CategoryRepository;
import com.example.lab1.presentation.exception.CategoryNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class CategoryServiceTest {

    private CategoryService categoryService;

    @Mock
    private CategoryRepository categoryRepository;

    private final CategoryMapper categoryMapper = Mappers.getMapper(CategoryMapper.class);

    @BeforeEach
    public void setUp() {
        categoryService = new CategoryService(categoryRepository, categoryMapper);
    }

    @Test
    void createCategory_ShouldReturnCategoryDto() {
        CreateCategoryRequest request = new CreateCategoryRequest();
        request.setName("Electronics");

        Category category = new Category("Electronics");
        CategoryDto expectedDto = CategoryDto.builder()
                .id(category.getId())
                .name(category.getName())
                .build();

        when(categoryRepository.save(any(Category.class))).thenReturn(category);

        CategoryDto actualDto = categoryService.createCategory(request);

        assertEquals(expectedDto, actualDto);
    }

    @Test
    void getCategoryById_ShouldReturnCategoryDto() {
        Category category = new Category("Electronics");
        CategoryDto expectedDto = CategoryDto.builder()
                .id(category.getId())
                .name(category.getName())
                .build();

        when(categoryRepository.findById(category.getId())).thenReturn(Optional.of(category));

        CategoryDto actualDto = categoryService.getCategoryById(category.getId());

        assertEquals(expectedDto, actualDto);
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
