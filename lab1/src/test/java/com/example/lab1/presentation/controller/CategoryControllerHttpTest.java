package com.example.lab1.presentation.controller;

import com.example.lab1.application.impl.CategoryServiceImpl;
import com.example.lab1.domain.exception.CategoryNotFoundException;
import com.example.lab1.domain.model.Category;
import com.example.lab1.presentation.exceptionHandler.GlobalExceptionHandler;
import com.example.lab1.presentation.mapper.CategoryMapperImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
@Import({GlobalExceptionHandler.class, CategoryMapperImpl.class})
class CategoryControllerHttpTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryServiceImpl categoryService;

    @Test
    void save_ShouldReturnCreatedCategoryDto() throws Exception {
        Category category = new Category("Electronics");
        UUID categoryId = category.getId();
        when(categoryService.createCategory(any())).thenReturn(category);

        mockMvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Electronics\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(categoryId.toString()))
                .andExpect(jsonPath("$.name").value("Electronics"));

        verify(categoryService).createCategory(argThat(request -> "Electronics".equals(request.getName())));
    }

    @Test
    void getById_ShouldReturnCategoryDto() throws Exception {
        Category category = new Category("Electronics");
        UUID categoryId = category.getId();
        when(categoryService.getCategoryById(categoryId)).thenReturn(category);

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
    void save_ShouldReturnInternalServerError_WhenJsonIsMalformed() throws Exception {
        mockMvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.title").value("Internal server error"))
                .andExpect(jsonPath("$.detail").value("An unexpected error has occurred."))
                .andExpect(jsonPath("$.instance").value("/api/categories"));
        verifyNoInteractions(categoryService);
    }

    @Test
    void save_ShouldReturnInternalServerError_WhenContentTypeIsUnsupported() throws Exception {
        mockMvc.perform(post("/api/categories").contentType(MediaType.TEXT_PLAIN)
                        .content("{\"name\":\"Electronics\"}"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.title").value("Internal server error"))
                .andExpect(jsonPath("$.detail").value("An unexpected error has occurred."))
                .andExpect(jsonPath("$.instance").value("/api/categories"));
        verifyNoInteractions(categoryService);
    }
}
