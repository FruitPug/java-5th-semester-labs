package com.example.lab1.infrastructure.security;

import com.example.lab1.domain.exception.ApiKeyAuthenticationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class ApiKeyAuthenticationFilterTest {

    private static final String ABC = "abc";
    private static final String ABC_SHA_256 = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";

    private AuthenticationEntryPoint entryPoint;
    private ApiKeyAuthenticationFilter filter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private MockFilterChain chain;

    @BeforeEach
    void setUp() {
        entryPoint = mock(AuthenticationEntryPoint.class);
        filter = new ApiKeyAuthenticationFilter(new ApiKeyProperties("X-API-KEY", List.of(ABC_SHA_256)), entryPoint);
        request = new MockHttpServletRequest("GET", "/api/products");
        response = new MockHttpServletResponse();
        chain = new MockFilterChain();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void keyWhoseDigestIsConfigured_ShouldAuthenticateAsReadOnlyClient() throws Exception {
        request.addHeader("X-API-KEY", ABC);

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isNotNull();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assert authentication != null;
        assertThat(authentication.getName()).isEqualTo(ApiKeyAuthenticationFilter.PRINCIPAL);
        assertThat(authentication.getAuthorities()).extracting("authority")
                .containsExactly(SecurityConfig.READ_AUTHORITY);
        verifyNoInteractions(entryPoint);
    }

    @Test
    void configuredDigestItself_ShouldNotBeAcceptedAsKey() throws Exception {
        request.addHeader("X-API-KEY", ABC_SHA_256);

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(entryPoint).commence(eq(request), eq(response), any(ApiKeyAuthenticationException.class));
    }

    @Test
    void requestWithoutKeyHeader_ShouldContinueUnauthenticated() throws Exception {
        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(entryPoint);
    }
}
