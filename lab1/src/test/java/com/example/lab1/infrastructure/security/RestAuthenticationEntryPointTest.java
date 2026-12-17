package com.example.lab1.infrastructure.security;

import com.example.lab1.domain.exception.ApiKeyAuthenticationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.web.servlet.HandlerExceptionResolver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RestAuthenticationEntryPointTest {

    private HandlerExceptionResolver resolver;
    private RestAuthenticationEntryPoint entryPoint;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        resolver = mock(HandlerExceptionResolver.class);
        entryPoint = new RestAuthenticationEntryPoint(resolver);
        request = new MockHttpServletRequest("GET", "/api/products");
        response = new MockHttpServletResponse();
    }

    @Test
    void missingCredentials_ShouldChallengeWithBearer() {
        AuthenticationException exception = new InsufficientAuthenticationException("no credentials");

        entryPoint.commence(request, response, exception);

        assertThat(response.getHeader("WWW-Authenticate")).isEqualTo("Bearer");
        verifyDelegated(exception);
    }

    @Test
    void invalidBearerToken_ShouldChallengeWithInvalidToken() {
        AuthenticationException exception = new OAuth2AuthenticationException("invalid_token");

        entryPoint.commence(request, response, exception);

        assertThat(response.getHeader("WWW-Authenticate")).isEqualTo("Bearer error=\"invalid_token\"");
        verifyDelegated(exception);
    }

    @Test
    void invalidApiKey_ShouldChallengeWithApiKey() {
        AuthenticationException exception = new ApiKeyAuthenticationException("Invalid API key");

        entryPoint.commence(request, response, exception);

        assertThat(response.getHeader("WWW-Authenticate")).isEqualTo("ApiKey");
        verifyDelegated(exception);
    }

    private void verifyDelegated(AuthenticationException exception) {
        assertThat(response.getStatus()).isEqualTo(401);
        verify(resolver).resolveException(request, response, null, exception);
    }
}
