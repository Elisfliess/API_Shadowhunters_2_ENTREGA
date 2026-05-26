# Rate Limiting

A API implementa limitação de taxa por cliente/IP.

## Regra configurada

- Limite: 5 requisições
- Janela de tempo: 60 segundos
- Identificação do cliente: IP da requisição
- Endpoints de Swagger, OpenAPI e H2 Console não entram no limite.

## Headers de resposta

Todas as respostas controladas pelo filtro recebem:

```http
X-RateLimit-Limit: 5
X-RateLimit-Remaining: quantidade_restante
X-RateLimit-Reset: segundos_para_resetar_a_janela
```

Quando o limite é excedido, também é retornado:

```http
Retry-After: segundos_para_tentar_novamente
```

## Resposta quando excede o limite

```http
HTTP/1.1 429 Too Many Requests
```

Exemplo:

```json
{
  "timestamp": "2026-05-20T19:30:00",
  "status": 429,
  "error": "Too Many Requests",
  "message": "Limite de requisições excedido. Aguarde antes de tentar novamente.",
  "path": "/personagens",
  "limite": 5,
  "retryAfter": 42
}
```

## Arquivo principal

```text
src/main/java/com/senac/Shadowhunters/config/RateLimitFilter.java
```
