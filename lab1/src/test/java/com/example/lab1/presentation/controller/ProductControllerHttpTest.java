package com.example.lab1.presentation.controller;

import com.example.lab1.application.CategoryService;
import com.example.lab1.application.ProductService;
import com.example.lab1.domain.exception.CategoryNotFoundException;
import com.example.lab1.domain.model.Category;
import com.example.lab1.domain.model.Product;
import com.example.lab1.presentation.exceptionHandler.GlobalExceptionHandler;
import com.example.lab1.presentation.mapper.ProductPresentationMapperImpl;
import com.example.lab1.infrastructure.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@Import({GlobalExceptionHandler.class, ProductPresentationMapperImpl.class, SecurityConfig.class})
@WithMockUser(authorities = SecurityConfig.WRITE_AUTHORITY)
class ProductControllerHttpTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean(name = "jwtDecoderByJwkKeySetUri")
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private CategoryService categoryService;

    @Test
    void createProduct_ShouldResolveCategoryAndReturnDto() throws Exception {
        Category category = category();
        Product product = product("Star lamp", category, 3);
        when(categoryService.getCategoryById(1L)).thenReturn(category);
        when(productService.createProduct(any(Product.class))).thenReturn(product);

        mockMvc.perform(post("/api/products")
                        .contentType("application/json")
                        .content(productJson("Star lamp", 1L, 3)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Star lamp"))
                .andExpect(jsonPath("$.categoryId").value(1));

        verify(categoryService).getCategoryById(1L);
        verify(productService).createProduct(any(Product.class));
    }

    @Test
    void createProduct_ShouldReturnNotFoundProblemForMissingCategory() throws Exception {
        when(categoryService.getCategoryById(99L)).thenThrow(new CategoryNotFoundException(99L));

        mockMvc.perform(post("/api/products")
                        .contentType("application/json")
                        .content(productJson("Star lamp", 99L, 3)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Category not found"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getAll_ShouldMapProductPage() throws Exception {
        Category category = category();
        Product product = product("Star lamp", category, 3);
        when(productService.getAllProducts(any())).thenReturn(new PageImpl<>(List.of(product)));

        mockMvc.perform(get("/api/products").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].categoryId").value(1));

        verify(productService).getAllProducts(PageRequest.of(0, 10));
    }

    @Test
    void getById_ShouldMapProduct() throws Exception {
        Product product = product("Star lamp", category(), 3);
        when(productService.getProductById(1L)).thenReturn(product);

        mockMvc.perform(get("/api/products/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Star lamp"))
                .andExpect(jsonPath("$.price").value(12.50));
    }

    @Test
    void update_ShouldResolveCategoryAndReturnUpdatedProduct() throws Exception {
        Category category = new Category(2L, "Gadgets");
        Product product = product("Moon lamp", category, 4);
        when(categoryService.getCategoryById(2L)).thenReturn(category);
        when(productService.updateProduct(any(Product.class), org.mockito.ArgumentMatchers.eq(1L))).thenReturn(product);

        mockMvc.perform(put("/api/products/{id}", 1L)
                        .contentType("application/json")
                        .content(productJson("Moon lamp", 2L, 4)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Moon lamp"))
                .andExpect(jsonPath("$.categoryId").value(2));
    }

    @Test
    void deleteById_ShouldReturnNoContent() throws Exception {
        mockMvc.perform(delete("/api/products/{id}", 1L))
                .andExpect(status().isNoContent());

        verify(productService).deleteProduct(1L);
    }

    @Test
    void invalidCreateRequest_ShouldReturnValidationProblem() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType("application/json")
                        .content("{\"name\":\"\",\"price\":0,\"categoryId\":null,\"quantity\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.status").value(400));
    }

    private static Category category() {
        return new Category(1L, "Lighting");
    }

    private static Product product(String name, Category category, int quantity) {
        return new Product(1L, name, "A star lamp", new BigDecimal("12.50"), category, quantity);
    }

    private static String productJson(String name, Long categoryId, int quantity) {
        return """
                {"name":"%s","description":"A star lamp","price":12.50,"categoryId":%d,"quantity":%d}
                """.formatted(name, categoryId, quantity);
    }
}
