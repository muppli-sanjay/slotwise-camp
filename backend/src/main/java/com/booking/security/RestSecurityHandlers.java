package com.booking.security;

import com.booking.dto.ErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

// Security errors happen before any controller runs, so GlobalExceptionHandler cannot see them. This class writes the same JSON error format for 401 and 403.
@Component
public class RestSecurityHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public RestSecurityHandlers(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    // No valid token
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,AuthenticationException e) throws IOException {
        write(response, 401, "Unauthorized", "Missing, invalid or expired token");
    }

    // Logged in, but the role is not allowed
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,AccessDeniedException e) throws IOException {
        write(response, 403, "Forbidden", "You do not have permission to do this");
    }

    private void write(HttpServletResponse response, int status, String error, String message)throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), ErrorResponse.of(status, error, message));
    }
}