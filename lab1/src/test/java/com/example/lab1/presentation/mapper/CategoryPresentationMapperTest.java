package com.example.lab1.presentation.mapper;

import com.example.lab1.application.dto.request.CreateCategoryRequest;
import com.example.lab1.application.dto.response.CategoryDto;
import com.example.lab1.domain.model.Category;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class CategoryPresentationMapperTest {

    private final CategoryPresentationMapper categoryMapper = new CategoryPresentationMapperImpl();

    @Test
    void toDto_ShouldMapCategory() {
        Category category = new Category(1L, "Electronics");

        CategoryDto dto = categoryMapper.toDto(category);

        assertNotNull(dto);
        assertEquals(category.getId(), dto.getId());
        assertEquals(category.getName(), dto.getName());
    }

    @Test
    void toDomain_ShouldMapRequestWithoutAnId() {
        CreateCategoryRequest request = new CreateCategoryRequest();
        request.setName("Electronics");

        Category category = categoryMapper.toDomain(request);

        assertNotNull(category);
        assertNull(category.getId());
        assertEquals(request.getName(), category.getName());
    }
}
