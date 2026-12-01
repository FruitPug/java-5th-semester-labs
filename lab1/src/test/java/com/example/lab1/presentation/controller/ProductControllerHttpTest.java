package com.example.lab1.presentation.controller;

import com.example.lab1.application.impl.CategoryServiceImpl;
import com.example.lab1.application.impl.ProductServiceImpl;
import com.example.lab1.domain.exception.CategoryNotFoundException;
import com.example.lab1.domain.exception.ProductNotFoundException;
import com.example.lab1.domain.model.Category;
import com.example.lab1.domain.model.Product;
import com.example.lab1.presentation.exceptionHandler.GlobalExceptionHandler;
import com.example.lab1.presentation.mapper.ProductMapperImpl;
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
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@Import({GlobalExceptionHandler.class, ProductMapperImpl.class})
class ProductControllerHttpTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductServiceImpl productService;

    @MockitoBean
    private CategoryServiceImpl categoryService;

    private String productJson(String name, String price, UUID categoryId) {
        return """
                {"name":"%s","description":"Description","price":%s,"categoryId":"%s","quantity":15}
                """.formatted(name, price, categoryId);
    }

    private Product product(Category category) {
        return new Product("Cosmic Laser", "Description", new BigDecimal("10.00"), category, 15);
    }

    @Test
    void save_ShouldReturnCreatedProduct() throws Exception {
        Category category = new Category("Electronics");
        UUID categoryId = category.getId();
        Product createdProduct = product(category);
        when(categoryService.getCategoryById(categoryId)).thenReturn(category);
        when(productService.createProduct(any())).thenReturn(createdProduct);

        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("Cosmic Laser", "10.00", categoryId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(createdProduct.getId().toString()))
                .andExpect(jsonPath("$.name").value("Cosmic Laser"))
                .andExpect(jsonPath("$.description").value("Description"))
                .andExpect(jsonPath("$.price").value(10.00))
                .andExpect(jsonPath("$.categoryId").value(categoryId.toString()))
                .andExpect(jsonPath("$.quantity").value(15));

        verify(categoryService).getCategoryById(categoryId);
        verify(productService).createProduct(argThat(created ->
                created.getName().equals("Cosmic Laser") && created.getDescription().equals("Description")
                        && created.getPrice().compareTo(new BigDecimal("10.00")) == 0
                        && created.getCategory() == category && created.getQuantity() == 15));
    }

    @Test
    void getAll_ShouldReturnRequestedPage() throws Exception {
        Category category = new Category("Electronics");
        Product product = product(category);
        PageRequest page = PageRequest.of(1, 2, Sort.by(Sort.Direction.DESC, "name"));
        when(productService.getAllProducts(page)).thenReturn(new PageImpl<>(List.of(product), page, 3));

        mockMvc.perform(get("/api/products").param("page", "1").param("size", "2")
                        .param("sort", "name,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(product.getId().toString()))
                .andExpect(jsonPath("$.content[0].name").value("Cosmic Laser"))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.number").value(1))
                .andExpect(jsonPath("$.size").value(2));

        verify(productService).getAllProducts(page);
    }

    @Test
    void getById_ShouldReturnProduct() throws Exception {
        Category category = new Category("Electronics");
        Product product = product(category);
        when(productService.getProductById(product.getId())).thenReturn(product);

        mockMvc.perform(get("/api/products/{id}", product.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(product.getId().toString()))
                .andExpect(jsonPath("$.name").value("Cosmic Laser"))
                .andExpect(jsonPath("$.categoryId").value(category.getId().toString()));

        verify(productService).getProductById(product.getId());
    }

    @Test
    void update_ShouldReturnUpdatedProduct() throws Exception {
        Category category = new Category("Electronics");
        UUID categoryId = category.getId();
        UUID id = UUID.randomUUID();
        Product updatedProduct = product(category);
        when(categoryService.getCategoryById(categoryId)).thenReturn(category);
        when(productService.updateProduct(any(), eq(id))).thenReturn(updatedProduct);

        mockMvc.perform(put("/api/products/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("Cosmic Laser", "10.00", categoryId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(updatedProduct.getId().toString()))
                .andExpect(jsonPath("$.name").value("Cosmic Laser"))
                .andExpect(jsonPath("$.categoryId").value(categoryId.toString()));

        verify(categoryService).getCategoryById(categoryId);
        verify(productService).updateProduct(argThat(updated ->
                updated.getName().equals("Cosmic Laser") && updated.getDescription().equals("Description")
                        && updated.getPrice().compareTo(new BigDecimal("10.00")) == 0
                        && updated.getCategory() == category && updated.getQuantity() == 15), eq(id));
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
        UUID categoryId = UUID.randomUUID();
        Category category = new Category("Electronics");
        when(categoryService.getCategoryById(categoryId)).thenReturn(category);
        when(productService.updateProduct(any(), eq(id))).thenThrow(new ProductNotFoundException(id));
        doThrow(new ProductNotFoundException(id)).when(productService).deleteProduct(id);

        mockMvc.perform(put("/api/products/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("Cosmic Laser", "10", categoryId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Product not found"))
                .andExpect(jsonPath("$.instance").value("/api/products/" + id));
        mockMvc.perform(delete("/api/products/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Product not found"))
                .andExpect(jsonPath("$.instance").value("/api/products/" + id));

        verify(categoryService).getCategoryById(categoryId);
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
        verifyNoInteractions(productService, categoryService);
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
        verifyNoInteractions(productService, categoryService);
    }

    @Test
    void saveAndUpdate_ShouldReturnNotFound_WhenCategoryDoesNotExist() throws Exception {
        UUID categoryId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        when(categoryService.getCategoryById(categoryId)).thenThrow(new CategoryNotFoundException(categoryId));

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
        verify(categoryService, times(2)).getCategoryById(categoryId);
        verifyNoInteractions(productService);
    }

    @Test
    void saveAndUpdate_ShouldReturnInternalServerError_WhenJsonIsMalformed() throws Exception {
        for (HttpMethod method : new HttpMethod[]{HttpMethod.POST, HttpMethod.PUT}) {
            String path = method == HttpMethod.POST ? "/api/products" : "/api/products/" + UUID.randomUUID();
            mockMvc.perform(request(method, path).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":"))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.title").value("Internal server error"))
                    .andExpect(jsonPath("$.detail").value("An unexpected error has occurred."))
                    .andExpect(jsonPath("$.instance").value(path));
        }
        verifyNoInteractions(productService, categoryService);
    }

    @Test
    void saveAndUpdate_ShouldReturnInternalServerError_WhenContentTypeIsUnsupported() throws Exception {
        for (HttpMethod method : new HttpMethod[]{HttpMethod.POST, HttpMethod.PUT}) {
            String path = method == HttpMethod.POST ? "/api/products" : "/api/products/" + UUID.randomUUID();
            mockMvc.perform(request(method, path).contentType(MediaType.TEXT_PLAIN)
                            .content(productJson("Cosmic Laser", "10", UUID.randomUUID())))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.title").value("Internal server error"))
                    .andExpect(jsonPath("$.detail").value("An unexpected error has occurred."))
                    .andExpect(jsonPath("$.instance").value(path));
        }
        verifyNoInteractions(productService, categoryService);
    }

    @Test
    void getById_ShouldReturnNotFoundProblem_WhenProductDoesNotExist() throws Exception {
        UUID productId = UUID.randomUUID();
        when(productService.getProductById(productId)).thenThrow(new ProductNotFoundException(productId));

        mockMvc.perform(get("/api/products/{id}", productId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Product not found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.instance").value("/api/products/" + productId));
    }
}
