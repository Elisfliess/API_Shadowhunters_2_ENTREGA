# Versionamento da API - V1 e V2

Este projeto agora possui versionamento por rota e por header.

## Versionamento por rota

### Personagens V1
```http
GET /api/v1/personagens
```

Resposta simplificada:
- id
- nome
- especie
- estaVivo

### Personagens V2
```http
GET /api/v2/personagens
```

Resposta ampliada:
- versao
- recurso
- totalRetornado
- dados
- versaoResposta
- descricao

### Missões V1
```http
GET /api/v1/missoes
```

Resposta simplificada:
- id
- descricao
- localizacao
- periculosidade

### Missões V2
```http
GET /api/v2/missoes
```

Resposta ampliada:
- versao
- recurso
- totalRetornado
- dados
- versaoResposta
- descricaoDetalhada

## Versionamento por header

Também foi mantido o versionamento por header personalizado:

```http
GET /api/personagens
X-API-Version: 1
```

```http
GET /api/personagens
X-API-Version: 2
```

## Arquivo principal criado

```text
src/main/java/com/senac/Shadowhunters/Controller/VersionamentoController.java
```

## Objetivo

Atender ao requisito 4.5:

- Implementar versionamento da API;
- Manter pelo menos duas versões de endpoint;
- Demonstrar diferença entre V1 e V2;
- Permitir uso de `X-API-Version`.
