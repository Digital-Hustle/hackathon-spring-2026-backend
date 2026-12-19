package com.hustle.rag_workspace_ms.security;

import com.hustle.rag_workspace_ms.repository.WorkspaceRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

@Configuration
public class WorkspaceAccessConfiguration implements WebMvcConfigurer {

    private final WorkspaceRepository workspaces;
    private final JwtParser tokens;

    public WorkspaceAccessConfiguration(WorkspaceRepository workspaces, @Value("${security.jwt.secret}") String secret) {
        this.workspaces = workspaces;
        this.tokens = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).build();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                if (!(handler instanceof HandlerMethod)) {
                    return true;
                }
                UUID owner = authenticatedOwner(request.getHeader(HttpHeaders.AUTHORIZATION));
                if (owner == null) {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    return false;
                }
                request.setAttribute("workspaceOwnerId", owner);

                Object names = request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
                if (names instanceof Map<?, ?> variables) {
                    Object workspace = variables.containsKey("workspaceId") ? variables.get("workspaceId") : variables.get("id");
                    if (workspace != null) {
                        try {
                            UUID workspaceId = UUID.fromString(workspace.toString());
                            if (!workspaces.existsByIdAndOwnerId(workspaceId, owner)) {
                                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                                return false;
                            }
                        } catch (IllegalArgumentException ex) {
                            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                            return false;
                        }
                    }
                }
                return true;
            }
        }).addPathPatterns("/api/v1/workspaces", "/api/v1/workspaces/**");
    }

    private UUID authenticatedOwner(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return null;
        }
        try {
            Claims claims = tokens.parseSignedClaims(authorization.substring("Bearer ".length())).getPayload();
            Date expiration = claims.getExpiration();
            if (expiration == null || !expiration.after(new Date())
                    || !"access".equals(claims.get("token_use", String.class))) {
                return null;
            }
            return UUID.fromString(claims.get("id", String.class));
        } catch (JwtException | IllegalArgumentException | NullPointerException ex) {
            return null;
        }
    }
}
