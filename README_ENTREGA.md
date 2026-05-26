# ShadowHunters API — Checklist de Entrega

## O que foi ajustado nesta versão

- Cabeçalho principal do Swagger/OpenAPI melhorado em `OpenApiConfig.java`.
- Descrição da API ampliada com entidades, relacionamentos, consultas e status codes.
- `ArmaController` ajustado para retornar respostas com HATEOAS usando `EntityModel` e `PagedModel`.
- Tratamento global de erros melhorado em `GerenciadorDeErros`.
- Criada resposta de erro padronizada em JSON com `ErroPadronizado`.
- Adicionado arquivo `.mvn/wrapper/maven-wrapper.properties`, corrigindo o problema de build quando o Dockerfile copia `.mvn`.
- Removidos campos de relacionamento que estavam indevidamente declarados dentro do `PersonagemController`.

## Requisitos atendidos

| Requisito | Situação |
|---|---|
| Spring Boot | Atendido |
| Java 17 ou superior | Atendido |
| Maven | Atendido |
| Banco H2 | Atendido |
| Spring Data JPA | Atendido |
| Mínimo de 5 entidades | Atendido |
| One-to-One | Atendido |
| One-to-Many | Atendido |
| Many-to-Many | Atendido |
| Bean Validation | Atendido |
| Enum | Atendido |
| CRUD completo | Atendido |
| Listagens paginadas | Atendido |
| Consulta personalizada por entidade | Atendido |
| Swagger/OpenAPI | Atendido |
| HATEOAS | Melhorado |
| Tratamento global de erros | Melhorado |

## Status codes documentados

- 200 OK
- 201 Created
- 204 No Content
- 400 Bad Request
- 404 Not Found
- 422 Unprocessable Entity
- 500 Internal Server Error

## Próximas melhorias recomendadas

Para deixar o projeto ainda mais profissional, as próximas melhorias seriam:

- Criar DTOs de entrada e saída.
- Criar camada Service entre Controller e Repository.
- Criar testes automatizados.
- Melhorar os exemplos de request/response em cada endpoint do Swagger.

## 4.1 Idempotência em operações POST

Foi implementado um mecanismo de idempotência para todas as operações `POST` da API.

### Header obrigatório

Todas as requisições `POST` devem enviar o header:

```http
X-Idempotency-Key: chave-unica-da-operacao
```

### Comportamento implementado

- Se o header `X-Idempotency-Key` não for enviado, a API retorna `400 Bad Request`.
- Se a mesma chave for enviada novamente com o mesmo corpo da requisição, a API retorna a mesma resposta da primeira operação, evitando cadastro duplicado.
- Se a mesma chave for reutilizada com um corpo diferente, a API retorna `409 Conflict`.
- O controle foi implementado na classe `IdempotencyService`, usando cache em memória com `ConcurrentHashMap`.

### Status codes relacionados

| Código | Situação |
|---|---|
| 201 Created | Recurso criado com sucesso |
| 400 Bad Request | Header `X-Idempotency-Key` ausente ou dados inválidos |
| 409 Conflict | Chave idempotente já utilizada com corpo diferente |

### Exemplo de requisição

```http
POST /personagens
X-Idempotency-Key: personagem-clary-001
Content-Type: application/json
```

```json
{
  "nome": "Clary Fray",
  "especie": "SHADOWHUNTER",
  "estaVivo": true
}
```
