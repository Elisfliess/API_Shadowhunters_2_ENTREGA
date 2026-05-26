# CORS

A API possui configuração de CORS para controlar quais aplicações front-end podem acessar os endpoints.

## Origens permitidas

- http://localhost:3000
- http://localhost:5173
- http://localhost:4200
- http://localhost:8080

## Métodos HTTP permitidos

- GET
- POST
- PUT
- PATCH
- DELETE
- OPTIONS

## Headers permitidos

- Content-Type
- Authorization
- X-API-Key
- X-Idempotency-Key

## Headers expostos

- X-RateLimit-Limit
- X-RateLimit-Remaining
- X-RateLimit-Reset
- Retry-After

## Observação

Requisições `OPTIONS`, usadas em preflight pelo navegador, são liberadas nos filtros de autenticação e rate limit para permitir a comunicação correta entre front-end e API.
