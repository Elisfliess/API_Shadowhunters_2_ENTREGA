package com.senac.Shadowhunters.exception;

import java.time.LocalDateTime;
import java.util.Map;

public record ErroPadronizado(
        LocalDateTime timestamp,
        int status,
        String erro,
        String mensagem,
        String path,
        Map<String, String> campos
) {
}
