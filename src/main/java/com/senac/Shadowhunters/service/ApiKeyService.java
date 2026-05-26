package com.senac.Shadowhunters.service;

import com.senac.Shadowhunters.model.ApiKey;
import com.senac.Shadowhunters.model.NivelAcesso;
import com.senac.Shadowhunters.repository.ApiKeyRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ApiKeyService {

    @Autowired
    private ApiKeyRepository repository;

    public ApiKey gerarChave(String nomeUsuario, NivelAcesso nivelAcesso) {
        String chave = UUID.randomUUID().toString();
        ApiKey apiKey = new ApiKey(nomeUsuario, chave, nivelAcesso);
        return repository.save(apiKey);
    }

    public boolean chaveValida(String chave) {
        return chave != null && !chave.isBlank() && repository.existsByChaveAndAtivaTrue(chave.trim());
    }

    public ApiKey revogar(Long id) {
        ApiKey apiKey = repository.findById(id)
                .orElseThrow(() -> new java.util.NoSuchElementException("Chave de API não encontrada."));

        apiKey.setAtiva(false);
        return repository.save(apiKey);
    }
}
