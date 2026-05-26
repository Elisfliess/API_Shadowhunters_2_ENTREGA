package com.senac.Shadowhunters.Controller;

import com.senac.Shadowhunters.exception.ConflitoDeNomeException;
import com.senac.Shadowhunters.model.Personagem;
import com.senac.Shadowhunters.repository.PersonagemRepository;
import com.senac.Shadowhunters.service.IdempotencyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/personagens")
@Tag(
        name = "Personagem",
        description = """
                Endpoints responsáveis pelo gerenciamento de personagens do universo ShadowHunters.

                A API permite cadastro, listagem, busca, atualização, remoção, consulta personalizada,
                navegação HATEOAS e demonstração de versionamento.

                Endpoints sensíveis exigem autenticação via X-API-Key.
                Operações POST utilizam idempotência via X-Idempotency-Key.
                """
)
public class PersonagemController {

    @Autowired
    private PersonagemRepository repository;

    @Autowired
    private IdempotencyService idempotencyService;

    @Autowired
    private PagedResourcesAssembler<Personagem> assembler;

    @GetMapping
    @Operation(
            summary = "Listar personagens",
            description = "Retorna todos os personagens cadastrados de forma paginada com links HATEOAS."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Personagens listados com sucesso"),
            @ApiResponse(responseCode = "400", description = "Parâmetros de paginação inválidos"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado no servidor")
    })
    public ResponseEntity<PagedModel<EntityModel<Personagem>>> listarTodos(
            @ParameterObject Pageable pageable
    ) {
        Page<Personagem> personagens = repository.findAll(pageable);

        PagedModel<EntityModel<Personagem>> model = assembler.toModel(
                personagens,
                p -> EntityModel.of(
                        p,
                        linkTo(methodOn(PersonagemController.class).buscarPorId(p.getId())).withSelfRel(),
                        linkTo(methodOn(PersonagemController.class).deletar(p.getId())).withRel("delete")
                )
        );

        return ResponseEntity.ok(model);
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Buscar personagem por ID",
            description = "Busca um personagem específico pelo ID informado e retorna links HATEOAS."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Personagem encontrado com sucesso"),
            @ApiResponse(responseCode = "400", description = "ID inválido informado"),
            @ApiResponse(responseCode = "404", description = "Personagem não encontrado"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado no servidor")
    })
    public ResponseEntity<EntityModel<Personagem>> buscarPorId(
            @Parameter(description = "ID do personagem", example = "1")
            @PathVariable Long id
    ) {
        return repository.findById(id)
                .map(p -> ResponseEntity.ok(
                        EntityModel.of(
                                p,
                                linkTo(methodOn(PersonagemController.class).buscarPorId(id)).withSelfRel(),
                                linkTo(methodOn(PersonagemController.class).listarTodos(Pageable.unpaged())).withRel("lista")
                        )
                ))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @SecurityRequirement(name = "ApiKeyAuth")
    @Operation(
            summary = "Cadastrar personagem",
            description = """
                    Cadastra um novo personagem.

                    Este endpoint:
                    - exige autenticação via X-API-Key;
                    - exige idempotência via X-Idempotency-Key;
                    - impede cadastro duplicado por nome;
                    - bloqueia cadastro em cascata de runas, institutos, armas ou missões.

                    O cadastro deve conter apenas os dados básicos do personagem.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Personagem criado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos, cadastro em cascata detectado ou header X-Idempotency-Key ausente"),
            @ApiResponse(responseCode = "401", description = "Chave de API ausente ou inválida"),
            @ApiResponse(responseCode = "403", description = "Sem permissão para cadastrar personagens"),
            @ApiResponse(responseCode = "409", description = "Nome duplicado ou conflito de idempotência"),
            @ApiResponse(responseCode = "422", description = "Erro de integridade nos dados enviados"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado no servidor")
    })
    public ResponseEntity<?> criar(
            @RequestHeader(value = "X-Idempotency-Key", required = false)
            String idempotencyKey,

            @Valid
            @RequestBody Personagem personagem
    ) {
        return idempotencyService.executar(idempotencyKey, personagem, () -> {
            if (personagem.getId() != null) {
                return ResponseEntity.badRequest()
                        .body("Erro: O campo 'id' não deve ser enviado no cadastro.");
            }

            if (repository.existsByNomeIgnoreCase(personagem.getNome())) {
                throw new ConflitoDeNomeException("Já existe um personagem cadastrado com esse nome.");
            }

            boolean temRelacionamentos =
                    personagem.getRunaPrincipal() != null ||
                            personagem.getInstituto() != null ||
                            (personagem.getArmas() != null && !personagem.getArmas().isEmpty()) ||
                            (personagem.getMissoes() != null && !personagem.getMissoes().isEmpty());

            if (temRelacionamentos) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body("""
                                Erro: Não é permitido cadastrar Runas, Institutos, Armas ou Missões junto com o Personagem.
                                Cadastre o personagem apenas com seus dados básicos: nome, especie e estaVivo.
                                Os demais itens devem ser cadastrados em seus próprios endpoints.
                                """);
            }

            Personagem salvo = repository.save(personagem);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(EntityModel.of(
                            salvo,
                            linkTo(methodOn(PersonagemController.class).buscarPorId(salvo.getId())).withSelfRel()
                    ));
        });
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name = "ApiKeyAuth")
    @Operation(
            summary = "Atualizar personagem",
            description = "Atualiza os dados básicos de um personagem existente. Endpoint protegido via X-API-Key."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Personagem atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "401", description = "Chave de API ausente ou inválida"),
            @ApiResponse(responseCode = "403", description = "Sem permissão para atualizar personagens"),
            @ApiResponse(responseCode = "404", description = "Personagem não encontrado"),
            @ApiResponse(responseCode = "409", description = "Nome duplicado"),
            @ApiResponse(responseCode = "422", description = "Erro de integridade"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado")
    })
    public ResponseEntity<Personagem> atualizar(
            @Parameter(description = "ID do personagem", example = "1")
            @PathVariable Long id,

            @Valid
            @RequestBody Personagem novosDados
    ) {
        return repository.findById(id).map(p -> {
            if (!p.getNome().equalsIgnoreCase(novosDados.getNome())
                    && repository.existsByNomeIgnoreCase(novosDados.getNome())) {
                throw new ConflitoDeNomeException("Já existe um personagem cadastrado com esse nome.");
            }

            p.setNome(novosDados.getNome());
            p.setEspecie(novosDados.getEspecie());
            p.setEstaVivo(novosDados.isEstaVivo());

            return ResponseEntity.ok(repository.save(p));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @SecurityRequirement(name = "ApiKeyAuth")
    @Operation(
            summary = "Deletar personagem",
            description = "Remove um personagem pelo ID informado. Endpoint protegido via X-API-Key."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Personagem deletado com sucesso"),
            @ApiResponse(responseCode = "400", description = "ID inválido informado"),
            @ApiResponse(responseCode = "401", description = "Chave de API ausente ou inválida"),
            @ApiResponse(responseCode = "403", description = "Sem permissão para deletar personagens"),
            @ApiResponse(responseCode = "404", description = "Personagem não encontrado"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado")
    })
    public ResponseEntity<Void> deletar(
            @Parameter(description = "ID do personagem", example = "1")
            @PathVariable Long id
    ) {
        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/busca")
    @Operation(
            summary = "Buscar personagem por nome",
            description = "Consulta personalizada que busca personagens por parte do nome, ignorando maiúsculas e minúsculas."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Busca realizada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Parâmetros inválidos"),
            @ApiResponse(responseCode = "404", description = "Nenhum personagem encontrado"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado")
    })
    public ResponseEntity<PagedModel<EntityModel<Personagem>>> buscarPorNome(
            @Parameter(description = "Parte do nome do personagem", example = "Clary")
            @RequestParam String nome,

            @ParameterObject Pageable pageable
    ) {
        Page<Personagem> busca = repository.findByNomeContainingIgnoreCase(nome, pageable);
        return ResponseEntity.ok(assembler.toModel(busca));
    }

    @GetMapping(value = "/versao", headers = "X-API-Version=1")
    @Operation(
            summary = "Endpoint versionado V1",
            description = "Demonstra versionamento por header usando X-API-Version com valor 1."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Versão 1 retornada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Header X-API-Version ausente ou inválido"),
            @ApiResponse(responseCode = "406", description = "Versão da API não suportada"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado")
    })
    public ResponseEntity<?> endpointVersionadoV1(
            @RequestHeader("X-API-Version") String versao
    ) {
        return ResponseEntity.ok(Map.of(
                "versao", versao,
                "mensagem", "Esta é a versão 1 do endpoint de personagens.",
                "formato", "Resposta simples para demonstração do versionamento por cabeçalho."
        ));
    }

    @GetMapping(value = "/versao", headers = "X-API-Version=2")
    @Operation(
            summary = "Endpoint versionado V2",
            description = "Demonstra versionamento por header usando X-API-Version com valor 2."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Versão 2 retornada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Header X-API-Version ausente ou inválido"),
            @ApiResponse(responseCode = "406", description = "Versão da API não suportada"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado")
    })
    public ResponseEntity<?> endpointVersionadoV2(
            @RequestHeader("X-API-Version") String versao
    ) {
        return ResponseEntity.ok(Map.of(
                "versao", versao,
                "mensagem", "Esta é a versão 2 do endpoint de personagens.",
                "mudanca", "A versão 2 retorna uma resposta mais detalhada.",
                "endpoint", "/personagens/versao",
                "headerObrigatorio", "X-API-Version"
        ));
    }

    @GetMapping(value = "/versao/personagens", headers = "X-API-Version=1")
    @Operation(
            summary = "Versão 1 - Listagem simplificada de personagens",
            description = "Endpoint demonstrativo da versão 1 para personagens."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Resposta V1 retornada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Header X-API-Version ausente ou inválido"),
            @ApiResponse(responseCode = "406", description = "Versão da API não suportada"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado")
    })
    public ResponseEntity<?> versao1Personagens() {
        return ResponseEntity.ok(Map.of(
                "versao", "v1",
                "mensagem", "Endpoint versão 1 de personagens",
                "total", repository.count()
        ));
    }

    @GetMapping(value = "/versao/personagens", headers = "X-API-Version=2")
    @Operation(
            summary = "Versão 2 - Listagem detalhada de personagens",
            description = "Endpoint demonstrativo da versão 2 para personagens."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Resposta V2 retornada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Header X-API-Version ausente ou inválido"),
            @ApiResponse(responseCode = "406", description = "Versão da API não suportada"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado")
    })
    public ResponseEntity<?> versao2Personagens() {
        return ResponseEntity.ok(Map.of(
                "versao", "v2",
                "mensagem", "Endpoint versão 2 de personagens",
                "hateoas", true,
                "total", repository.count()
        ));
    }

    @GetMapping(value = "/versao/missoes", headers = "X-API-Version=1")
    @Operation(
            summary = "Versão 1 - Missões",
            description = "Endpoint demonstrativo da versão 1 para missões."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Resposta V1 retornada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Header X-API-Version ausente ou inválido"),
            @ApiResponse(responseCode = "406", description = "Versão da API não suportada"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado")
    })
    public ResponseEntity<?> versao1Missoes() {
        return ResponseEntity.ok(Map.of(
                "versao", "v1",
                "recurso", "missoes"
        ));
    }

    @GetMapping(value = "/versao/missoes", headers = "X-API-Version=2")
    @Operation(
            summary = "Versão 2 - Missões",
            description = "Endpoint demonstrativo da versão 2 para missões."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Resposta V2 retornada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Header X-API-Version ausente ou inválido"),
            @ApiResponse(responseCode = "406", description = "Versão da API não suportada"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado")
    })
    public ResponseEntity<?> versao2Missoes() {
        return ResponseEntity.ok(Map.of(
                "versao", "v2",
                "recurso", "missoes",
                "status", "detalhado"
        ));
    }
}