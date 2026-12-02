package com.dsc5003.fooddelivery.auth;

import com.dsc5003.fooddelivery.common.ErrorCode;
import com.dsc5003.fooddelivery.common.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtService jwtService;
    private final ObjectMapper objectMapper;

    public JwtInterceptor(JwtService jwtService, ObjectMapper objectMapper) {
        this.jwtService = jwtService;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String path = request.getRequestURI();
        String header = request.getHeader("Authorization");
        // EventSource cannot set headers; allow the admin SSE endpoint to use ?token=.
        if ((header == null || !header.startsWith("Bearer ")) && "/api/admin/orders/stream".equals(path)) {
            String queryToken = request.getParameter("token");
            if (queryToken != null && !queryToken.isBlank()) {
                header = "Bearer " + queryToken;
            }
        }
        if (header == null || !header.startsWith("Bearer ")) {
            writeError(response, ErrorCode.UNAUTHORIZED);
            return false;
        }

        try {
            AuthUser user = jwtService.parse(header.substring(7));
            if (path.startsWith("/api/admin") && !AuthUser.ROLE_ADMIN.equals(user.role())) {
                writeError(response, ErrorCode.FORBIDDEN);
                return false;
            }
            if (path.startsWith("/api/user") && !AuthUser.ROLE_USER.equals(user.role())) {
                writeError(response, ErrorCode.FORBIDDEN);
                return false;
            }
            LoginContext.set(user);
            return true;
        } catch (ExpiredJwtException ex) {
            writeError(response, ErrorCode.TOKEN_EXPIRED);
            return false;
        } catch (JwtException | IllegalArgumentException ex) {
            writeError(response, ErrorCode.UNAUTHORIZED);
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        LoginContext.clear();
    }

    private void writeError(HttpServletResponse response, ErrorCode errorCode) throws IOException {
        response.setStatus(errorCode.httpStatus());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(Result.error(errorCode)));
    }
}
