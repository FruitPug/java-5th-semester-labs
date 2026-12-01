package com.example.lab1.presentation.controller;

import com.example.lab1.application.service.ProductService;
import com.example.lab1.presentation.exception.CategoryNotFoundException;
import com.example.lab1.presentation.exception.GlobalExceptionHandler;
import com.example.lab1.presentation.exception.ProductNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@Import(GlobalExceptionHandler.class)
class ProductControllerHttpTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    private String productJson(String name, String price, UUID categoryId) {
        return """
                {"name":"%s","description":"Description","price":%s,"categoryId":"%s","quantity":15}
                """.formatted(name, price, categoryId);
    }

    @Test
    void saveAndUpdate_ShouldRejectBlankName() throws Exception {
        for (HttpMethod method : new HttpMethod[]{HttpMethod.POST, HttpMethod.PUT}) {
            String path = method == HttpMethod.POST ? "/api/products" : "/api/products/" + UUID.randomUUID();
            mockMvc.perform(request(method, path).contentType(MediaType.APPLICATION_JSON)
                            .content(productJson("   ", "10", UUID.randomUUID())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Validation failed"))
                    .andExpect(jsonPath("$.detail").value(containsString("Field 'name'")))
                    .andExpect(jsonPath("$.instance").value(path));
        }
        verifyNoInteractions(productService);
    }

    @Test
    void saveAndUpdate_ShouldRejectNegativePrice() throws Exception {
        for (HttpMethod method : new HttpMethod[]{HttpMethod.POST, HttpMethod.PUT}) {
            String path = method == HttpMethod.POST ? "/api/products" : "/api/products/" + UUID.randomUUID();
            mockMvc.perform(request(method, path).contentType(MediaType.APPLICATION_JSON)
                            .content(productJson("Cosmic Laser", "-1", UUID.randomUUID())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Validation failed"))
                    .andExpect(jsonPath("$.detail").value(containsString("Field 'price'")))
                    .andExpect(jsonPath("$.instance").value(path));
        }
        verifyNoInteractions(productService);
    }

    @Test
    void saveAndUpdate_ShouldReturnNotFound_WhenCategoryDoesNotExist() throws Exception {
        UUID categoryId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        when(productService.createProduct(any())).thenThrow(new CategoryNotFoundException(categoryId));
        when(productService.updateProduct(any(), eq(productId))).thenThrow(new CategoryNotFoundException(categoryId));

        for (HttpMethod method : new HttpMethod[]{HttpMethod.POST, HttpMethod.PUT}) {
            String path = method == HttpMethod.POST ? "/api/products" : "/api/products/" + productId;
            mockMvc.perform(request(method, path).contentType(MediaType.APPLICATION_JSON)
                            .content(productJson("Cosmic Laser", "10", categoryId)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.title").value("Category not found"))
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.detail").value(containsString(categoryId.toString())))
                    .andExpect(jsonPath("$.instance").value(path));
        }
        verify(productService).createProduct(any());
        verify(productService).updateProduct(any(), eq(productId));
    }

    @Test
    void saveAndUpdate_ShouldRejectMalformedJson() throws Exception {
        for (HttpMethod method : new HttpMethod[]{HttpMethod.POST, HttpMethod.PUT}) {
            String path = method == HttpMethod.POST ? "/api/products" : "/api/products/" + UUID.randomUUID();
            mockMvc.perform(request(method, path).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":"))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(productService);
    }

    @Test
    void saveAndUpdate_ShouldRejectWrongContentType() throws Exception {
        for (HttpMethod method : new HttpMethod[]{HttpMethod.POST, HttpMethod.PUT}) {
            String path = method == HttpMethod.POST ? "/api/products" : "/api/products/" + UUID.randomUUID();
            mockMvc.perform(request(method, path).contentType(MediaType.TEXT_PLAIN)
                            .content(productJson("Cosmic Laser", "10", UUID.randomUUID())))
                    .andExpect(status().isUnsupportedMediaType());
        }
        verifyNoInteractions(productService);
    }

    @Test
    void getById_ShouldReturnNotFoundProblem_WhenProductDoesNotExist() throws Exception {
        UUID productId = UUID.randomUUID();

        when(productService.getProductById(productId))
                .thenThrow(new ProductNotFoundException(productId));

        mockMvc.perform(get("/api/products/{id}", productId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Product not found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.instance")
                        .value("/api/products/" + productId));
    }
}
