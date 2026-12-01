package com.example.lab1.presentation.controller;

import com.example.lab1.application.dto.response.CategoryDto;
import com.example.lab1.application.service.CategoryService;
import com.example.lab1.presentation.exception.CategoryNotFoundException;
import com.example.lab1.presentation.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
@Import(GlobalExceptionHandler.class)
class CategoryControllerHttpTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    @Test
    void save_ShouldReturnCreatedCategoryDto() throws Exception {
        UUID categoryId = UUID.randomUUID();
        CategoryDto expectedDto = CategoryDto.builder().id(categoryId).name("Electronics").build();
        when(categoryService.createCategory(any())).thenReturn(expectedDto);

        mockMvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Electronics\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(categoryId.toString()))
                .andExpect(jsonPath("$.name").value("Electronics"));

        verify(categoryService).createCategory(argThat(request -> "Electronics".equals(request.getName())));
    }

    @Test
    void getById_ShouldReturnCategoryDto() throws Exception {
        UUID categoryId = UUID.randomUUID();
        CategoryDto expectedDto = CategoryDto.builder().id(categoryId).name("Electronics").build();
        when(categoryService.getCategoryById(categoryId)).thenReturn(expectedDto);

        mockMvc.perform(get("/api/categories/{id}", categoryId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(categoryId.toString()))
                .andExpect(jsonPath("$.name").value("Electronics"));

        verify(categoryService).getCategoryById(categoryId);
    }

    @Test
    void getById_ShouldReturnNotFound_WhenCategoryDoesNotExist() throws Exception {
        UUID categoryId = UUID.randomUUID();
        when(categoryService.getCategoryById(categoryId)).thenThrow(new CategoryNotFoundException(categoryId));

        mockMvc.perform(get("/api/categories/{id}", categoryId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Category not found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value(containsString(categoryId.toString())))
                .andExpect(jsonPath("$.instance").value("/api/categories/" + categoryId));

        verify(categoryService).getCategoryById(categoryId);
    }

    @Test
    void save_ShouldRejectInvalidNames() throws Exception {
        for (String name : new String[]{"", "   ", "ab", "a".repeat(51)}) {
            mockMvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"%s\"}".formatted(name)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Validation failed"))
                    .andExpect(jsonPath("$.detail").value(containsString("Field 'name'")))
                    .andExpect(jsonPath("$.instance").value("/api/categories"));
        }
        verifyNoInteractions(categoryService);
    }

    @Test
    void save_ShouldRejectMalformedJson() throws Exception {
        mockMvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(categoryService);
    }

    @Test
    void save_ShouldRejectWrongContentType() throws Exception {
        mockMvc.perform(post("/api/categories").contentType(MediaType.TEXT_PLAIN)
                        .content("{\"name\":\"Electronics\"}"))
                .andExpect(status().isUnsupportedMediaType());
        verifyNoInteractions(categoryService);
    }
}
