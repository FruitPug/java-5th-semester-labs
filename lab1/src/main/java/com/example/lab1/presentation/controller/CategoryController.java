package com.example.lab1.presentation.controller;

import com.example.lab1.application.dto.request.CreateCategoryRequest;
import com.example.lab1.application.dto.response.CategoryDto;
import com.example.lab1.application.CategoryService;
import com.example.lab1.domain.model.Category;
import com.example.lab1.presentation.mapper.CategoryPresentationMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;
    private final CategoryPresentationMapper categoryMapper;

    @PostMapping
    public ResponseEntity<CategoryDto> createCategory(
            @Valid @RequestBody CreateCategoryRequest request
    ) {
        Category category = categoryMapper.toDomain(request);
        return new ResponseEntity<>(categoryMapper.toDto(categoryService.createCategory(category)), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CategoryDto> getCategoryById(@PathVariable Long id) {
        return new ResponseEntity<>(categoryMapper.toDto(categoryService.getCategoryById(id)), HttpStatus.OK);
    }
}
