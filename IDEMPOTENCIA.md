# Idempotência — Requisito 4.1

A API implementa idempotência nas operações `POST` utilizando o header `X-Idempotency-Key`.

## Classe criada

```text
src/main/java/com/senac/Shadowhunters/service/IdempotencyService.java
```

## Endpoints alterados

- `POST /personagens`
- `POST /runas`
- `POST /armas`
- `POST /institutos`
- `POST /missoes`

## Funcionamento

1. O cliente envia uma chave única no header `X-Idempotency-Key`.
2. A API gera uma assinatura do corpo enviado.
3. Se a chave ainda não foi usada, a operação é processada normalmente.
4. Se a chave já foi usada com o mesmo corpo, a API devolve a resposta salva da primeira execução.
5. Se a chave já foi usada com corpo diferente, a API retorna `409 Conflict`.

## Exemplo correto

```http
POST /armas
X-Idempotency-Key: arma-serafim-001
Content-Type: application/json
```

```json
{
  "nome": "Lâmina Serafim",
  "tipoMaterial": "Adamas"
}
```

## Respostas possíveis

| Código | Significado |
|---|---|
| 201 | Criado com sucesso |
| 400 | Header ausente ou dados inválidos |
| 409 | Chave já usada com corpo diferente |
| 422 | Erro de integridade dos dados |
| 500 | Erro interno |
