package com.senac.Shadowhunters.config;

import com.senac.Shadowhunters.service.ApiKeyService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;

@Component
@Order(2)
public class ApiKeyFilter extends OncePerRequestFilter {

    private static final String API_KEY_HEADER = "X-API-Key";

    @Autowired
    private ApiKeyService apiKeyService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        String metodo = request.getMethod();

        if (metodo.equalsIgnoreCase("OPTIONS")) {
            return true;
        }

        if (path.startsWith("/swagger-ui")
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/h2-console")
                || path.equals("/swagger-ui.html")) {
            return true;
        }

        if (path.equals("/api-keys/gerar") && metodo.equalsIgnoreCase("POST")) {
            return true;
        }

        if (path.startsWith("/api-keys")) {
            return false;
        }

        return !(metodo.equalsIgnoreCase("POST")
                || metodo.equalsIgnoreCase("PUT")
                || metodo.equalsIgnoreCase("PATCH")
                || metodo.equalsIgnoreCase("DELETE"));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String chave = request.getHeader(API_KEY_HEADER);

        if (!apiKeyService.chaveValida(chave)) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");

            String json = """
                    {
                      "timestamp": "%s",
                      "status": 401,
                      "error": "Unauthorized",
                      "message": "Acesso negado. Informe uma chave de API válida no header X-API-Key.",
                      "path": "%s"
                    }
                    """.formatted(LocalDateTime.now(), request.getRequestURI());

            response.getWriter().write(json);
            return;
        }

        filterChain.doFilter(request, response);
    }
}
