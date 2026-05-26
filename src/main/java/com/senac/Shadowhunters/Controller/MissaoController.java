package com.senac.Shadowhunters.Controller;

import com.senac.Shadowhunters.model.Missao;
import com.senac.Shadowhunters.exception.ConflitoDeNomeException;
import com.senac.Shadowhunters.model.NivelPericulosidade;
import com.senac.Shadowhunters.service.IdempotencyService;
import com.senac.Shadowhunters.repository.MissaoRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/missoes")
@Tag(
        name = "Missão",
        description = """
                Endpoints responsáveis pelo gerenciamento das missões ShadowHunters.

                As missões representam atividades de patrulha, investigação, combate ou proteção,
                podendo possuir diferentes níveis de periculosidade.

                Endpoints sensíveis exigem autenticação via X-API-Key.
                """
)
public class MissaoController {

    @Autowired
    private MissaoRepository repository;

    @Autowired
    private IdempotencyService idempotencyService;

    @Autowired
    private PagedResourcesAssembler<Missao> assembler;

    @GetMapping
    @Operation(
            summary = "Listar missões",
            description = "Retorna todas as missões cadastradas de forma paginada com links HATEOAS."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Missões listadas com sucesso"),
            @ApiResponse(responseCode = "400", description = "Parâmetros de paginação inválidos"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado no servidor")
    })
    public ResponseEntity<PagedModel<EntityModel<Missao>>> findAll(
            @ParameterObject Pageable pageable
    ) {
        return ResponseEntity.ok(
                assembler.toModel(
                        repository.findAll(pageable),
                        m -> EntityModel.of(
                                m,
                                linkTo(methodOn(MissaoController.class).findById(m.getId())).withSelfRel()
                        )
                )
        );
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Buscar missão por ID",
            description = "Busca uma missão específica pelo ID informado e retorna seus dados com link HATEOAS."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Missão encontrada com sucesso"),
            @ApiResponse(responseCode = "400", description = "ID inválido informado"),
            @ApiResponse(responseCode = "404", description = "Missão não encontrada"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado no servidor")
    })
    public ResponseEntity<EntityModel<Missao>> findById(
            @Parameter(description = "ID da missão", example = "1")
            @PathVariable Long id
    ) {
        return repository.findById(id)
                .map(m -> ResponseEntity.ok(
                        EntityModel.of(
                                m,
                                linkTo(methodOn(MissaoController.class).findById(id)).withSelfRel()
                        )
                ))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @SecurityRequirement(name = "ApiKeyAuth")
    @Operation(
            summary = "Cadastrar missão",
            description = """
                    Cadastra uma nova missão no sistema.

                    Este endpoint:
                    - exige autenticação via X-API-Key
                    - utiliza idempotência via X-Idempotency-Key
                    - impede cadastro de missões com descrição duplicada

                    Headers obrigatórios:
                    X-API-Key: sua-chave
                    X-Idempotency-Key: chave-idempotente
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Missão criada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos ou header X-Idempotency-Key ausente"),
            @ApiResponse(responseCode = "401", description = "Chave de API ausente ou inválida"),
            @ApiResponse(responseCode = "403", description = "Sem permissão para criar missões"),
            @ApiResponse(responseCode = "409", description = "Descrição duplicada ou conflito de idempotência"),
            @ApiResponse(responseCode = "422", description = "Erro de integridade nos dados enviados"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado no servidor")
    })
    public ResponseEntity<?> create(
            @RequestHeader(value = "X-Idempotency-Key", required = false)
            String idempotencyKey,

            @Valid
            @RequestBody Missao m
    ) {
        return idempotencyService.executar(idempotencyKey, m, () -> {
            if (repository.existsByDescricaoIgnoreCase(m.getDescricao())) {
                throw new ConflitoDeNomeException("Já existe uma missão cadastrada com essa descrição.");
            }

            return ResponseEntity.status(HttpStatus.CREATED).body(repository.save(m));
        });
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name = "ApiKeyAuth")
    @Operation(
            summary = "Atualizar missão",
            description = "Atualiza os dados de uma missão existente. Endpoint protegido via X-API-Key."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Missão atualizada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos ou ID inválido"),
            @ApiResponse(responseCode = "401", description = "Chave de API ausente ou inválida"),
            @ApiResponse(responseCode = "403", description = "Sem permissão para atualizar missões"),
            @ApiResponse(responseCode = "404", description = "Missão não encontrada"),
            @ApiResponse(responseCode = "409", description = "Descrição duplicada"),
            @ApiResponse(responseCode = "422", description = "Erro de integridade"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado")
    })
    public ResponseEntity<Missao> update(
            @Parameter(description = "ID da missão", example = "1")
            @PathVariable Long id,

            @Valid
            @RequestBody Missao newM
    ) {
        return repository.findById(id).map(m -> {
            m.setDescricao(newM.getDescricao());
            m.setPericulosidade(newM.getPericulosidade());
            m.setLocalizacao(newM.getLocalizacao());
            return ResponseEntity.ok(repository.save(m));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @SecurityRequirement(name = "ApiKeyAuth")
    @Operation(
            summary = "Deletar missão",
            description = "Remove uma missão pelo ID informado. Endpoint protegido via X-API-Key."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Missão deletada com sucesso"),
            @ApiResponse(responseCode = "400", description = "ID inválido informado"),
            @ApiResponse(responseCode = "401", description = "Chave de API ausente ou inválida"),
            @ApiResponse(responseCode = "403", description = "Sem permissão para deletar missões"),
            @ApiResponse(responseCode = "404", description = "Missão não encontrada"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado")
    })
    public ResponseEntity<Void> delete(
            @Parameter(description = "ID da missão", example = "1")
            @PathVariable Long id
    ) {
        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/perigo")
    @Operation(
            summary = "Buscar missões por nível de periculosidade",
            description = """
                    Consulta personalizada que retorna missões filtradas pelo nível de periculosidade.

                    Valores esperados dependem do enum NivelPericulosidade cadastrado no projeto,
                    como BAIXA, MEDIA, ALTA ou CRITICA.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Busca realizada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Nível de periculosidade inválido"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado")
    })
    public ResponseEntity<PagedModel<EntityModel<Missao>>> findByPerigo(
            @Parameter(description = "Nível de periculosidade da missão", example = "ALTA")
            @RequestParam NivelPericulosidade nivel,

            @ParameterObject Pageable pageable
    ) {
        return ResponseEntity.ok(
                assembler.toModel(repository.findByPericulosidade(nivel, pageable))
        );
    }
}