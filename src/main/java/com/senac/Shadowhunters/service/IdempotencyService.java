package com.senac.Shadowhunters.service;

import com.senac.Shadowhunters.exception.ErroPadronizado;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

@Service
public class IdempotencyService {

    private final Map<String, IdempotencyRecord> cache = new ConcurrentHashMap<>();

    public ResponseEntity<?> executar(String idempotencyKey, Object payload, Supplier<ResponseEntity<?>> operacao) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return ResponseEntity.badRequest().body(criarErro(
                    HttpStatus.BAD_REQUEST,
                    "O header X-Idempotency-Key é obrigatório para operações POST.",
                    "X-Idempotency-Key"
            ));
        }

        String chave = idempotencyKey.trim();
        String fingerprint = gerarFingerprint(payload);

        synchronized (cache) {
            IdempotencyRecord existente = cache.get(chave);

            if (existente != null) {
                if (!existente.fingerprint().equals(fingerprint)) {
                    return ResponseEntity.status(HttpStatus.CONFLICT).body(criarErro(
                            HttpStatus.CONFLICT,
                            "A chave idempotente informada já foi usada em uma operação POST com corpo diferente.",
                            "X-Idempotency-Key"
                    ));
                }

                return ResponseEntity
                        .status(existente.status())
                        .headers(existente.headers())
                        .body(existente.body());
            }

            ResponseEntity<?> resposta = operacao.get();

            if (resposta.getStatusCode().is2xxSuccessful()) {
                cache.put(chave, new IdempotencyRecord(
                        fingerprint,
                        resposta.getStatusCode().value(),
                        resposta.getHeaders(),
                        resposta.getBody()
                ));
            }

            return resposta;
        }
    }

    private String gerarFingerprint(Object payload) {
        if (payload == null) {
            return "null";
        }

        return payload.toString();
    }

    private ErroPadronizado criarErro(HttpStatus status, String mensagem, String path) {
        return new ErroPadronizado(
                LocalDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                mensagem,
                path,
                null
        );
    }

    private record IdempotencyRecord(
            String fingerprint,
            int status,
            HttpHeaders headers,
            Object body
    ) {
    }
}