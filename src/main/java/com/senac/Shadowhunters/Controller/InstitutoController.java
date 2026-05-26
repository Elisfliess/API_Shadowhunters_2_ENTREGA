package com.senac.Shadowhunters.Controller;

import com.senac.Shadowhunters.model.Instituto;
import com.senac.Shadowhunters.exception.ConflitoDeNomeException;
import com.senac.Shadowhunters.service.IdempotencyService;
import com.senac.Shadowhunters.repository.InstitutoRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/institutos")
@Tag(
        name = "Instituto",
        description = """
                Endpoints responsáveis pelo gerenciamento dos Institutos ShadowHunters.

                Os institutos representam sedes dos Caçadores de Sombras espalhadas por diferentes cidades.
                
                A API permite:
                - cadastro de institutos
                - atualização de informações
                - busca paginada
                - consultas por cidade
                - remoção de institutos
                
                Endpoints sensíveis exigem autenticação via X-API-Key.
                """
)
public class InstitutoController {

    @Autowired
    private InstitutoRepository repository;

    @Autowired
    private IdempotencyService idempotencyService;

    @Autowired
    private PagedResourcesAssembler<Instituto> assembler;

    @GetMapping
    @Operation(
            summary = "Listar institutos",
            description = """
                    Retorna todos os institutos cadastrados de forma paginada utilizando HATEOAS.
                    
                    Permite navegação entre páginas e acesso aos links dos recursos relacionados.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Institutos listados com sucesso"),
            @ApiResponse(responseCode = "400", description = "Parâmetros de paginação inválidos"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado no servidor")
    })
    public ResponseEntity<PagedModel<EntityModel<Instituto>>> listar(
            @ParameterObject Pageable pageable
    ) {
        Page<Instituto> institutos = repository.findAll(pageable);

        return ResponseEntity.ok(
                assembler.toModel(
                        institutos,
                        i -> EntityModel.of(
                                i,
                                linkTo(methodOn(InstitutoController.class).buscar(i.getId())).withSelfRel()
                        )
                )
        );
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Buscar instituto por ID",
            description = """
                    Busca um instituto específico utilizando o ID informado.
                    
                    Retorna os dados do instituto e links HATEOAS relacionados.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Instituto encontrado com sucesso"),
            @ApiResponse(responseCode = "400", description = "ID inválido informado"),
            @ApiResponse(responseCode = "404", description = "Instituto não encontrado"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado no servidor")
    })
    public ResponseEntity<EntityModel<Instituto>> buscar(
            @Parameter(description = "ID do instituto", example = "1")
            @PathVariable Long id
    ) {

        return repository.findById(id)
                .map(i -> ResponseEntity.ok(
                        EntityModel.of(
                                i,
                                linkTo(methodOn(InstitutoController.class).buscar(id)).withSelfRel()
                        )
                ))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @SecurityRequirement(name = "ApiKeyAuth")
    @Operation(
            summary = "Cadastrar instituto",
            description = """
                    Realiza o cadastro de um novo instituto.
                    
                    Este endpoint:
                    - exige autenticação via X-API-Key
                    - utiliza idempotência via X-Idempotency-Key
                    - impede cadastro de cidades duplicadas
                    
                    Exemplo de headers:
                    
                    X-API-Key: sua-chave
                    X-Idempotency-Key: abc123
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Instituto criado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos ou header obrigatório ausente"),
            @ApiResponse(responseCode = "401", description = "Chave de API ausente ou inválida"),
            @ApiResponse(responseCode = "403", description = "Sem permissão para realizar esta operação"),
            @ApiResponse(responseCode = "409", description = "Cidade já cadastrada ou conflito de idempotência"),
            @ApiResponse(responseCode = "422", description = "Erro de integridade nos dados enviados"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado no servidor")
    })
    public ResponseEntity<?> criar(
            @RequestHeader(value = "X-Idempotency-Key", required = false)
            String idempotencyKey,

            @Valid
            @RequestBody Instituto instituto
    ) {

        return idempotencyService.executar(idempotencyKey, instituto, () -> {

            if (repository.existsByNomeCidadeIgnoreCase(instituto.getNomeCidade())) {
                throw new ConflitoDeNomeException(
                        "Já existe um instituto cadastrado com essa cidade."
                );
            }

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(repository.save(instituto));
        });
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name = "ApiKeyAuth")
    @Operation(
            summary = "Atualizar instituto",
            description = """
                    Atualiza os dados de um instituto existente.
                    
                    Endpoint protegido via X-API-Key.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Instituto atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "401", description = "Chave de API ausente ou inválida"),
            @ApiResponse(responseCode = "403", description = "Sem permissão para atualizar"),
            @ApiResponse(responseCode = "404", description = "Instituto não encontrado"),
            @ApiResponse(responseCode = "409", description = "Cidade duplicada"),
            @ApiResponse(responseCode = "422", description = "Erro de integridade"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado")
    })
    public ResponseEntity<Instituto> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody Instituto novo
    ) {

        return repository.findById(id).map(i -> {

            i.setNomeCidade(novo.getNomeCidade());
            i.setChefeDoInstituto(novo.getChefeDoInstituto());

            return ResponseEntity.ok(repository.save(i));

        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @SecurityRequirement(name = "ApiKeyAuth")
    @Operation(
            summary = "Deletar instituto",
            description = """
                    Remove um instituto do sistema utilizando o ID informado.
                    
                    Endpoint protegido via X-API-Key.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Instituto removido com sucesso"),
            @ApiResponse(responseCode = "400", description = "ID inválido"),
            @ApiResponse(responseCode = "401", description = "Chave de API ausente ou inválida"),
            @ApiResponse(responseCode = "403", description = "Sem permissão para deletar"),
            @ApiResponse(responseCode = "404", description = "Instituto não encontrado"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado")
    })
    public ResponseEntity<Void> deletar(
            @PathVariable Long id
    ) {

        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        repository.deleteById(id);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/cidade")
    @Operation(
            summary = "Buscar instituto por cidade",
            description = """
                    Realiza busca paginada de institutos utilizando o nome da cidade.
                    
                    A busca não diferencia letras maiúsculas e minúsculas.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Busca realizada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Parâmetros inválidos"),
            @ApiResponse(responseCode = "404", description = "Nenhum instituto encontrado"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado")
    })
    public ResponseEntity<PagedModel<EntityModel<Instituto>>> buscarPorCidade(

            @Parameter(
                    description = "Nome da cidade do instituto",
                    example = "Nova York"
            )
            @RequestParam String nomeCidade,

            @ParameterObject Pageable pageable
    ) {

        return ResponseEntity.ok(
                assembler.toModel(
                        repository.findByNomeCidadeContainingIgnoreCase(nomeCidade, pageable),
                        i -> EntityModel.of(
                                i,
                                linkTo(methodOn(InstitutoController.class).buscar(i.getId())).withSelfRel()
                        )
                )
        );
    }
}