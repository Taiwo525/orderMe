package com.orderme.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.orderme.dto.ErrorResponse;
import com.orderme.model.IdempotencyRecord;
import com.orderme.service.IdempotencyService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Interceptor to handle idempotency for POST/PUT/PATCH requests
 * Checks for Idempotency-Key header and prevents duplicate processing
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IdempotencyInterceptor implements HandlerInterceptor {

    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String method = request.getMethod();
        
        // Only check idempotency for state-changing operations
        if (!HttpMethod.POST.matches(method) && !HttpMethod.PUT.matches(method) && !HttpMethod.PATCH.matches(method)) {
            return true;
        }

        // Skip for certain endpoints
        String path = request.getRequestURI();
        if (path.contains("/auth/") || path.contains("/public/") || path.contains("/webhook/")) {
            return true;
        }

        String idempotencyKey = request.getHeader(IDEMPOTENCY_KEY_HEADER);
        
        // Idempotency key is optional but recommended for critical operations
        if (idempotencyKey == null || idempotencyKey.isEmpty()) {
            // For payment endpoints, idempotency key is required
            if (path.contains("/payments/")) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                
                ErrorResponse error = ErrorResponse.builder()
                        .errorCode("IDEMPOTENCY_KEY_REQUIRED")
                        .message("Idempotency-Key header is required for payment operations")
                        .timestamp(LocalDateTime.now())
                        .path(path)
                        .build();
                
                response.getWriter().write(objectMapper.writeValueAsString(error));
                return false;
            }
            return true;
        }

        // Validate idempotency key format
        if (!idempotencyService.isValidIdempotencyKey(idempotencyKey)) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            
            ErrorResponse error = ErrorResponse.builder()
                    .errorCode("INVALID_IDEMPOTENCY_KEY")
                    .message("Idempotency key must be between 16 and 255 characters")
                    .timestamp(LocalDateTime.now())
                    .path(path)
                    .build();
            
            response.getWriter().write(objectMapper.writeValueAsString(error));
            return false;
        }

        // Check if request with this idempotency key was already processed
        Optional<IdempotencyRecord> existingRecord = idempotencyService.checkIdempotency(idempotencyKey);
        
        if (existingRecord.isPresent()) {
            IdempotencyRecord record = existingRecord.get();
            
            log.info("Returning cached response for idempotency key: {}", idempotencyKey);
            
            // Return the cached response
            response.setStatus(record.getResponseStatus());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(record.getResponseBody());
            
            return false;
        }

        // Store idempotency key in request attribute for later use
        request.setAttribute("idempotencyKey", idempotencyKey);
        
        return true;
    }
}
