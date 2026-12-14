package com.example.lab1.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.security.api-keys=it-key")
class SecurityIT extends IntegrationTestBase {

    private static final String MISSING_CATEGORY_URL = "/api/categories/" + Long.MAX_VALUE;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void requestWithoutCredentials_IsRejected() throws Exception {
        mockMvc.perform(get(MISSING_CATEGORY_URL))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Unauthorized"));
    }

    @Test
    void requestWithJwt_ReachesController() throws Exception {
        mockMvc.perform(get(MISSING_CATEGORY_URL).with(jwt()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Category not found"));
    }

    @Test
    void requestWithValidApiKey_ReachesController() throws Exception {
        mockMvc.perform(get(MISSING_CATEGORY_URL).header("X-API-KEY", "it-key"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Category not found"));
    }

    @Test
    void requestWithInvalidApiKey_IsRejected() throws Exception {
        mockMvc.perform(get(MISSING_CATEGORY_URL).header("X-API-KEY", "nope"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid API key."));
    }
}
