package com.example.lab1.presentation.controller;

import com.example.lab1.application.dto.response.ProductDto;
import com.example.lab1.application.service.ProductService;
import com.example.lab1.presentation.exception.CategoryNotFoundException;
import com.example.lab1.presentation.exception.GlobalExceptionHandler;
import com.example.lab1.presentation.exception.ProductNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

    private ProductDto product(UUID id, UUID categoryId) {
        return ProductDto.builder().id(id).name("Cosmic Laser").description("Description")
                .price(new BigDecimal("10.00")).categoryId(categoryId).quantity(15).build();
    }

    @Test
    void save_ShouldReturnCreatedProduct() throws Exception {
        UUID id = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        when(productService.createProduct(any())).thenReturn(product(id, categoryId));

        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("Cosmic Laser", "10.00", categoryId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.name").value("Cosmic Laser"))
                .andExpect(jsonPath("$.description").value("Description"))
                .andExpect(jsonPath("$.price").value(10.00))
                .andExpect(jsonPath("$.categoryId").value(categoryId.toString()))
                .andExpect(jsonPath("$.quantity").value(15));

        verify(productService).createProduct(argThat(request ->
                request.getName().equals("Cosmic Laser") && request.getDescription().equals("Description")
                        && request.getPrice().compareTo(new BigDecimal("10.00")) == 0
                        && request.getCategoryId().equals(categoryId) && request.getQuantity() == 15));
    }

    @Test
    void getAll_ShouldReturnRequestedPage() throws Exception {
        UUID id = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        PageRequest page = PageRequest.of(1, 2, Sort.by(Sort.Direction.DESC, "name"));
        when(productService.getAllProducts(page)).thenReturn(new PageImpl<>(List.of(product(id, categoryId)), page, 3));

        mockMvc.perform(get("/api/products").param("page", "1").param("size", "2")
                        .param("sort", "name,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id.toString()))
                .andExpect(jsonPath("$.content[0].name").value("Cosmic Laser"))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.number").value(1))
                .andExpect(jsonPath("$.size").value(2));

        verify(productService).getAllProducts(page);
    }

    @Test
    void getById_ShouldReturnProduct() throws Exception {
        UUID id = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        when(productService.getProductById(id)).thenReturn(product(id, categoryId));

        mockMvc.perform(get("/api/products/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.name").value("Cosmic Laser"))
                .andExpect(jsonPath("$.categoryId").value(categoryId.toString()));

        verify(productService).getProductById(id);
    }

    @Test
    void update_ShouldReturnUpdatedProduct() throws Exception {
        UUID id = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        when(productService.updateProduct(any(), eq(id))).thenReturn(product(id, categoryId));

        mockMvc.perform(put("/api/products/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("Cosmic Laser", "10.00", categoryId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.name").value("Cosmic Laser"))
                .andExpect(jsonPath("$.categoryId").value(categoryId.toString()));

        verify(productService).updateProduct(argThat(request ->
                request.getName().equals("Cosmic Laser") && request.getDescription().equals("Description")
                        && request.getPrice().compareTo(new BigDecimal("10.00")) == 0
                        && request.getCategoryId().equals(categoryId) && request.getQuantity() == 15), eq(id));
    }

    @Test
    void deleteById_ShouldReturnNoContent() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/products/{id}", id))
                .andExpect(status().isNoContent())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string(""));

        verify(productService).deleteProduct(id);
    }

    @Test
    void updateAndDelete_ShouldReturnNotFound_WhenProductDoesNotExist() throws Exception {
        UUID id = UUID.randomUUID();
        when(productService.updateProduct(any(), eq(id))).thenThrow(new ProductNotFoundException(id));
        doThrow(new ProductNotFoundException(id)).when(productService).deleteProduct(id);

        mockMvc.perform(put("/api/products/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("Cosmic Laser", "10", UUID.randomUUID())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Product not found"))
                .andExpect(jsonPath("$.instance").value("/api/products/" + id));
        mockMvc.perform(delete("/api/products/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Product not found"))
                .andExpect(jsonPath("$.instance").value("/api/products/" + id));

        verify(productService).updateProduct(any(), eq(id));
        verify(productService).deleteProduct(id);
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
