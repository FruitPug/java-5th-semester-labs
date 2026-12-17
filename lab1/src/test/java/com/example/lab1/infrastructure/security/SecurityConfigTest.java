package com.example.lab1.infrastructure.security;

import com.example.lab1.application.CategoryService;
import com.example.lab1.domain.model.Category;
import com.example.lab1.presentation.controller.CategoryController;
import com.example.lab1.presentation.exceptionHandler.GlobalExceptionHandler;
import com.example.lab1.presentation.mapper.CategoryPresentationMapperImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
@Import({GlobalExceptionHandler.class, CategoryPresentationMapperImpl.class, SecurityConfig.class})
class SecurityConfigTest {

    private static final String API_KEY_HEADER = "X-API-KEY";
    private static final String CATEGORY_URL = "/api/categories/1";
    private static final String CATEGORIES_URL = "/api/categories";
    private static final String CATEGORY_JSON = "{\"name\":\"Electronics\"}";

    @DynamicPropertySource
    static void apiKeyHashes(DynamicPropertyRegistry registry) {
        registry.add("app.security.api-key-hashes",
                () -> TestApiKeys.sha256Hex("test-key") + "," + TestApiKeys.sha256Hex("second-key"));
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    @MockitoBean(name = "jwtDecoderByJwkKeySetUri")
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setUp() {
        when(categoryService.getCategoryById(1L)).thenReturn(new Category(1L, "Electronics"));
    }

    @Test
    void requestWithoutCredentials_ShouldReturn401Problem() throws Exception {
        mockMvc.perform(get(CATEGORY_URL))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.instance").value(CATEGORY_URL))
                .andExpect(jsonPath("$.detail").value(
                        "Authentication is required: provide a Bearer token or an API key header."));

        verifyNoInteractions(categoryService);
    }

    @Test
    void writeRequestWithoutCredentials_ShouldReturn401NotCsrf403() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Electronics\"}"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(categoryService);
    }

    @Test
    void swaggerAndApiDocs_ShouldNotRequireAuthentication() throws Exception {
        int swaggerStatus = mockMvc.perform(get("/swagger-ui/index.html")).andReturn().getResponse().getStatus();
        int docsStatus = mockMvc.perform(get("/v3/api-docs")).andReturn().getResponse().getStatus();

        assertThat(swaggerStatus).isNotEqualTo(401);
        assertThat(docsStatus).isNotEqualTo(401);
    }

    @Test
    void validApiKey_ShouldAuthenticateRequest() throws Exception {
        mockMvc.perform(get(CATEGORY_URL).header(API_KEY_HEADER, "test-key"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Electronics"));
    }

    @Test
    void anyOfConfiguredApiKeys_ShouldBeAccepted() throws Exception {
        mockMvc.perform(get(CATEGORY_URL).header(API_KEY_HEADER, "second-key"))
                .andExpect(status().isOk());
    }

    @Test
    void invalidApiKey_ShouldReturn401Problem() throws Exception {
        mockMvc.perform(get(CATEGORY_URL).header(API_KEY_HEADER, "wrong-key"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "ApiKey"))
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.detail").value("Invalid API key."));

        verifyNoInteractions(categoryService);
    }

    @Test
    void configuredDigest_ShouldNotWorkAsApiKey() throws Exception {
        mockMvc.perform(get(CATEGORY_URL).header(API_KEY_HEADER, TestApiKeys.sha256Hex("test-key")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid API key."));

        verifyNoInteractions(categoryService);
    }

    @Test
    void blankApiKey_ShouldReturn401Problem() throws Exception {
        mockMvc.perform(get(CATEGORY_URL).header(API_KEY_HEADER, " "))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid API key."));
    }

    @Test
    void mockJwt_ShouldAuthenticateRequest() throws Exception {
        mockMvc.perform(get(CATEGORY_URL).with(jwtWithScope("api.read")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Electronics"));
    }

    @Test
    void bearerTokenAcceptedByDecoder_ShouldAuthenticateRequest() throws Exception {
        Jwt jwt = Jwt.withTokenValue("good-token")
                .header("alg", "RS256")
                .subject("dev-user")
                .claim("scope", "api.read")
                .build();
        when(jwtDecoder.decode("good-token")).thenReturn(jwt);

        mockMvc.perform(get(CATEGORY_URL).header("Authorization", "Bearer good-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Electronics"));
    }

    @Test
    void bearerTokenRejectedByDecoder_ShouldReturn401Problem() throws Exception {
        when(jwtDecoder.decode("forged-token")).thenThrow(new BadJwtException("Invalid signature"));

        mockMvc.perform(get(CATEGORY_URL).header("Authorization", "Bearer forged-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer error=\"invalid_token\""))
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.detail").value("Invalid or expired bearer token."));

        verifyNoInteractions(categoryService);
    }

    @Test
    void apiKey_ShouldNotBeAllowedToWrite() throws Exception {
        mockMvc.perform(post(CATEGORIES_URL)
                        .header(API_KEY_HEADER, "test-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CATEGORY_JSON))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Forbidden"))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.instance").value(CATEGORIES_URL));

        verifyNoInteractions(categoryService);
    }

    @Test
    void jwtWithReadScopeOnly_ShouldNotBeAllowedToWrite() throws Exception {
        mockMvc.perform(post(CATEGORIES_URL)
                        .with(jwtWithScope("api.read"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CATEGORY_JSON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Forbidden"));

        verifyNoInteractions(categoryService);
    }

    @Test
    void jwtWithWriteScope_ShouldBeAllowedToWrite() throws Exception {
        when(categoryService.createCategory(any(Category.class))).thenReturn(new Category(1L, "Electronics"));

        mockMvc.perform(post(CATEGORIES_URL)
                        .with(jwtWithScope("api.write"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CATEGORY_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Electronics"));

        verify(categoryService).createCategory(any(Category.class));
    }

    @Test
    void jwtWithWriteScopeOnly_ShouldAlsoBeAllowedToRead() throws Exception {
        mockMvc.perform(get(CATEGORY_URL).with(jwtWithScope("api.write")))
                .andExpect(status().isOk());
    }

    @Test
    void jwtWithoutApiScopes_ShouldBeForbiddenEvenToRead() throws Exception {
        mockMvc.perform(get(CATEGORY_URL).with(jwtWithScope("profile")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Forbidden"));

        verifyNoInteractions(categoryService);
    }

    private static RequestPostProcessor jwtWithScope(String scope) {
        return jwt().jwt(token -> token.claim("scope", scope));
    }
}
