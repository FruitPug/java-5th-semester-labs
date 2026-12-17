package com.example.lab1.presentation.controller;

import com.example.lab1.application.CategoryService;
import com.example.lab1.domain.exception.CategoryNotFoundException;
import com.example.lab1.domain.model.Category;
import com.example.lab1.presentation.exceptionHandler.GlobalExceptionHandler;
import com.example.lab1.presentation.mapper.CategoryPresentationMapperImpl;
import com.example.lab1.infrastructure.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
@Import({GlobalExceptionHandler.class, CategoryPresentationMapperImpl.class, SecurityConfig.class})
@WithMockUser(authorities = SecurityConfig.WRITE_AUTHORITY)
class CategoryControllerHttpTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean(name = "jwtDecoderByJwkKeySetUri")
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private CategoryService categoryService;

    @Test
    void createCategory_ShouldMapRequestAndReturnCreatedDto() throws Exception {
        Category category = new Category(1L, "Electronics");
        when(categoryService.createCategory(any(Category.class))).thenReturn(category);

        mockMvc.perform(post("/api/categories")
                        .contentType("application/json")
                        .content("{\"name\":\"Electronics\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Electronics"));

        verify(categoryService).createCategory(any(Category.class));
    }

    @Test
    void getCategoryById_ShouldReturnNotFoundProblem() throws Exception {
        when(categoryService.getCategoryById(42L)).thenThrow(new CategoryNotFoundException(42L));

        mockMvc.perform(get("/api/categories/{id}", 42L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Category not found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.instance").value("/api/categories/42"));
    }
}
