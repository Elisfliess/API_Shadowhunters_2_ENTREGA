package com.senac.Shadowhunters.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Order(1)
public class RateLimitFilter extends OncePerRequestFilter {

    private static final int LIMITE_REQUISICOES = 5;
    private static final long JANELA_EM_SEGUNDOS = 60;
    private static final long JANELA_EM_MILLIS = JANELA_EM_SEGUNDOS * 1000;

    private final Map<String, RateLimitRecord> clientes = new ConcurrentHashMap<>();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();

        if (request.getMethod().equalsIgnoreCase("OPTIONS")) {
            return true;
        }

        return path.startsWith("/swagger-ui")
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/h2-console")
                || path.equals("/swagger-ui.html")
                || path.startsWith("/favicon");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String cliente = obterIpCliente(request);
        long agora = System.currentTimeMillis();

        RateLimitRecord registro = clientes.compute(cliente, (ip, atual) -> {
            if (atual == null || agora >= atual.resetEmMillis()) {
                return new RateLimitRecord(1, agora + JANELA_EM_MILLIS);
            }

            return new RateLimitRecord(atual.requisicoes() + 1, atual.resetEmMillis());
        });

        long segundosParaReset = Math.max(1, (registro.resetEmMillis() - agora + 999) / 1000);
        int restante = Math.max(0, LIMITE_REQUISICOES - registro.requisicoes());

        response.setHeader("X-RateLimit-Limit", String.valueOf(LIMITE_REQUISICOES));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(restante));
        response.setHeader("X-RateLimit-Reset", String.valueOf(segundosParaReset));

        if (registro.requisicoes() > LIMITE_REQUISICOES) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", String.valueOf(segundosParaReset));
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");

            String json = """
                    {
                      "timestamp": "%s",
                      "status": 429,
                      "error": "Too Many Requests",
                      "message": "Limite de requisições excedido. Aguarde antes de tentar novamente.",
                      "path": "%s",
                      "limite": %d,
                      "retryAfter": %d
                    }
                    """.formatted(
                    LocalDateTime.now(),
                    request.getRequestURI(),
                    LIMITE_REQUISICOES,
                    segundosParaReset
            );

            response.getWriter().write(json);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String obterIpCliente(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");

        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }

        return request.getRemoteAddr();
    }

    private record RateLimitRecord(
            int requisicoes,
            long resetEmMillis
    ) {
    }
}
