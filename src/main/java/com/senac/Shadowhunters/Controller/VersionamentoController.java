package com.senac.Shadowhunters.Controller;

import com.senac.Shadowhunters.model.Missao;
import com.senac.Shadowhunters.model.Personagem;
import com.senac.Shadowhunters.repository.MissaoRepository;
import com.senac.Shadowhunters.repository.PersonagemRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@Tag(name = "Versionamento da API", description = "Endpoints demonstrando versionamento em V1 e V2")
public class VersionamentoController {

    @Autowired
    private PersonagemRepository personagemRepository;

    @Autowired
    private MissaoRepository missaoRepository;

    @GetMapping("/api/v1/personagens")
    @Operation(
            summary = "V1 - Listar personagens",
            description = "Versão 1 do endpoint de personagens. Retorna uma resposta simples com id, nome, espécie e situação de vida."
    )
    public ResponseEntity<List<Map<String, Object>>> listarPersonagensV1() {
        List<Map<String, Object>> resposta = personagemRepository.findAll(PageRequest.of(0, 10))
                .getContent()
                .stream()
                .map(this::personagemV1)
                .toList();

        return ResponseEntity.ok(resposta);
    }

    @GetMapping("/api/v2/personagens")
    @Operation(
            summary = "V2 - Listar personagens",
            description = "Versão 2 do endpoint de personagens. Retorna uma resposta mais completa, com metadados e estrutura de dados ampliada."
    )
    public ResponseEntity<Map<String, Object>> listarPersonagensV2() {
        List<Map<String, Object>> dados = personagemRepository.findAll(PageRequest.of(0, 10))
                .getContent()
                .stream()
                .map(this::personagemV2)
                .toList();

        Map<String, Object> resposta = new LinkedHashMap<>();
        resposta.put("versao", "v2");
        resposta.put("recurso", "personagens");
        resposta.put("totalRetornado", dados.size());
        resposta.put("dados", dados);

        return ResponseEntity.ok(resposta);
    }

    @GetMapping("/api/v1/missoes")
    @Operation(
            summary = "V1 - Listar missões",
            description = "Versão 1 do endpoint de missões. Retorna uma resposta simples com id, descrição, localização e periculosidade."
    )
    public ResponseEntity<List<Map<String, Object>>> listarMissoesV1() {
        List<Map<String, Object>> resposta = missaoRepository.findAll(PageRequest.of(0, 10))
                .getContent()
                .stream()
                .map(this::missaoV1)
                .toList();

        return ResponseEntity.ok(resposta);
    }

    @GetMapping("/api/v2/missoes")
    @Operation(
            summary = "V2 - Listar missões",
            description = "Versão 2 do endpoint de missões. Retorna uma resposta mais completa, com metadados e estrutura de dados ampliada."
    )
    public ResponseEntity<Map<String, Object>> listarMissoesV2() {
        List<Map<String, Object>> dados = missaoRepository.findAll(PageRequest.of(0, 10))
                .getContent()
                .stream()
                .map(this::missaoV2)
                .toList();

        Map<String, Object> resposta = new LinkedHashMap<>();
        resposta.put("versao", "v2");
        resposta.put("recurso", "missoes");
        resposta.put("totalRetornado", dados.size());
        resposta.put("dados", dados);

        return ResponseEntity.ok(resposta);
    }

    @GetMapping(value = "/api/personagens", headers = "X-API-Version=1")
    @Operation(
            summary = "Header V1 - Listar personagens",
            description = "Demonstra versionamento por cabeçalho personalizado usando X-API-Version: 1."
    )
    public ResponseEntity<List<Map<String, Object>>> listarPersonagensHeaderV1() {
        return listarPersonagensV1();
    }

    @GetMapping(value = "/api/personagens", headers = "X-API-Version=2")
    @Operation(
            summary = "Header V2 - Listar personagens",
            description = "Demonstra versionamento por cabeçalho personalizado usando X-API-Version: 2."
    )
    public ResponseEntity<Map<String, Object>> listarPersonagensHeaderV2() {
        return listarPersonagensV2();
    }

    private Map<String, Object> personagemV1(Personagem personagem) {
        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("id", personagem.getId());
        mapa.put("nome", personagem.getNome());
        mapa.put("especie", personagem.getEspecie());
        mapa.put("estaVivo", personagem.isEstaVivo());
        return mapa;
    }

    private Map<String, Object> personagemV2(Personagem personagem) {
        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("id", personagem.getId());
        mapa.put("nome", personagem.getNome());
        mapa.put("especie", personagem.getEspecie());
        mapa.put("estaVivo", personagem.isEstaVivo());
        mapa.put("versaoResposta", "v2");
        mapa.put("descricao", "Resposta ampliada da versão 2 do recurso Personagem.");
        return mapa;
    }

    private Map<String, Object> missaoV1(Missao missao) {
        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("id", missao.getId());
        mapa.put("descricao", missao.getDescricao());
        mapa.put("localizacao", missao.getLocalizacao());
        mapa.put("periculosidade", missao.getPericulosidade());
        return mapa;
    }

    private Map<String, Object> missaoV2(Missao missao) {
        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("id", missao.getId());
        mapa.put("descricao", missao.getDescricao());
        mapa.put("localizacao", missao.getLocalizacao());
        mapa.put("periculosidade", missao.getPericulosidade());
        mapa.put("versaoResposta", "v2");
        mapa.put("descricaoDetalhada", "Resposta ampliada da versão 2 do recurso Missão.");
        return mapa;
    }
}
