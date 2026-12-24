package com.growfin.task_management_api.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;

class SecurityErrorHandlerTest {

    @Test
    void accessDeniedReturnsConsistentJson() throws Exception {
        JsonMapper mapper = JsonMapper.builder().findAndAddModules().build();
        SecurityErrorHandler handler = new SecurityErrorHandler(mapper);
        MockHttpServletRequest request = new MockHttpServletRequest("PUT", "/api/tasks/1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        handler.handle(request, response, new AccessDeniedException("internal detail"));
        assertEquals(403, response.getStatus());
        assertEquals("application/json", response.getContentType());
        var body = mapper.readTree(response.getContentAsString());
        assertEquals(403, body.get("status").asInt());
        assertEquals("Access denied", body.get("message").asText());
        assertEquals("/api/tasks/1", body.get("path").asText());
    }
}
