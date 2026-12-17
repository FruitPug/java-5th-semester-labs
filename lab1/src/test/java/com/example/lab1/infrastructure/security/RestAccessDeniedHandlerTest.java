package com.example.lab1.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.servlet.HandlerExceptionResolver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RestAccessDeniedHandlerTest {

    @Test
    void handle_ShouldSetForbiddenAndDelegateToExceptionResolver() {
        HandlerExceptionResolver resolver = mock(HandlerExceptionResolver.class);
        MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/api/products/1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AccessDeniedException exception = new AccessDeniedException("Access Denied");

        new RestAccessDeniedHandler(resolver).handle(request, response, exception);

        assertThat(response.getStatus()).isEqualTo(403);
        verify(resolver).resolveException(request, response, null, exception);
    }
}
