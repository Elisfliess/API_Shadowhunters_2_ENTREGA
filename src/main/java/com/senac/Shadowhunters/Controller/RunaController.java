package com.senac.Shadowhunters.Controller;

import com.senac.Shadowhunters.exception.ConflitoDeNomeException;
import com.senac.Shadowhunters.model.Runa;
import com.senac.Shadowhunters.repository.RunaRepository;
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
@RequestMapping("/runas")
@Tag(
        name = "Runa",
        description = """
                Endpoints responsáveis pelo gerenciamento de Runas do universo ShadowHunters.

                As runas representam marcas angelicais utilizadas pelos Caçadores de Sombras
                para adquirir habilidades especiais, proteção, força e cura.

                A API permite:
                - cadastro de runas
                - atualização de informações
                - exclusão
                - consultas personalizadas
                - paginação
                - navegação HATEOAS

                Endpoints sensíveis exigem autenticação via X-API-Key.
                Operações POST utilizam idempotência via X-Idempotency-Key.
                """
)
public class RunaController {

    @Autowired
    private RunaRepository repository;

    @Autowired
    private IdempotencyService idempotencyService;

    @Autowired
    private PagedResourcesAssembler<Runa> assembler;

    @GetMapping
    @Operation(
            summary = "Listar runas",
            description = """
                    Retorna todas as runas cadastradas de forma paginada utilizando HATEOAS.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Runas listadas com sucesso"),
            @ApiResponse(responseCode = "400", description = "Parâmetros de paginação inválidos"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado no servidor")
    })
    public ResponseEntity<PagedModel<EntityModel<Runa>>> findAll(
            @ParameterObject Pageable pageable
    ) {

        return ResponseEntity.ok(
                assembler.toModel(
                        repository.findAll(pageable),
                        r -> EntityModel.of(
                                r,
                                linkTo(methodOn(RunaController.class).findById(r.getId())).withSelfRel()
                        )
                )
        );
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Buscar runa por ID",
            description = """
                    Busca uma runa específica utilizando o ID informado.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Runa encontrada com sucesso"),
            @ApiResponse(responseCode = "400", description = "ID inválido informado"),
            @ApiResponse(responseCode = "404", description = "Runa não encontrada"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado no servidor")
    })
    public ResponseEntity<EntityModel<Runa>> findById(

            @Parameter(description = "ID da runa", example = "1")
            @PathVariable Long id
    ) {

        return repository.findById(id)
                .map(r -> ResponseEntity.ok(
                        EntityModel.of(
                                r,
                                linkTo(methodOn(RunaController.class).findById(id)).withSelfRel()
                        )
                ))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @SecurityRequirement(name = "ApiKeyAuth")
    @Operation(
            summary = "Cadastrar runa",
            description = """
                    Realiza o cadastro de uma nova runa.

                    Este endpoint:
                    - exige autenticação via X-API-Key
                    - utiliza idempotência via X-Idempotency-Key
                    - impede cadastro de runas com nomes duplicados

                    Headers obrigatórios:
                    X-API-Key: sua-chave
                    X-Idempotency-Key: chave-idempotente
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Runa criada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos ou header X-Idempotency-Key ausente"),
            @ApiResponse(responseCode = "401", description = "Chave de API ausente ou inválida"),
            @ApiResponse(responseCode = "403", description = "Sem permissão para cadastrar runas"),
            @ApiResponse(responseCode = "409", description = "Nome duplicado ou conflito de idempotência"),
            @ApiResponse(responseCode = "422", description = "Erro de integridade nos dados enviados"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado no servidor")
    })
    public ResponseEntity<?> create(

            @RequestHeader(value = "X-Idempotency-Key", required = false)
            String idempotencyKey,

            @Valid
            @RequestBody Runa r
    ) {

        return idempotencyService.executar(idempotencyKey, r, () -> {

            if (repository.existsByNomeIgnoreCase(r.getNome())) {
                throw new ConflitoDeNomeException(
                        "Já existe uma runa cadastrada com esse nome."
                );
            }

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(repository.save(r));
        });
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name = "ApiKeyAuth")
    @Operation(
            summary = "Atualizar runa",
            description = """
                    Atualiza os dados de uma runa existente.

                    Endpoint protegido via X-API-Key.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Runa atualizada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "401", description = "Chave de API ausente ou inválida"),
            @ApiResponse(responseCode = "403", description = "Sem permissão para atualizar runas"),
            @ApiResponse(responseCode = "404", description = "Runa não encontrada"),
            @ApiResponse(responseCode = "409", description = "Nome duplicado"),
            @ApiResponse(responseCode = "422", description = "Erro de integridade"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado")
    })
    public ResponseEntity<Runa> update(

            @Parameter(description = "ID da runa", example = "1")
            @PathVariable Long id,

            @Valid
            @RequestBody Runa newR
    ) {

        return repository.findById(id).map(r -> {

            if (!r.getNome().equalsIgnoreCase(newR.getNome())
                    && repository.existsByNomeIgnoreCase(newR.getNome())) {

                throw new ConflitoDeNomeException(
                        "Já existe uma runa cadastrada com esse nome."
                );
            }

            r.setNome(newR.getNome());
            r.setEfeito(newR.getEfeito());
            r.setNivelDeDor(newR.getNivelDeDor());

            return ResponseEntity.ok(repository.save(r));

        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @SecurityRequirement(name = "ApiKeyAuth")
    @Operation(
            summary = "Deletar runa",
            description = """
                    Remove uma runa do sistema utilizando o ID informado.

                    Endpoint protegido via X-API-Key.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Runa deletada com sucesso"),
            @ApiResponse(responseCode = "400", description = "ID inválido informado"),
            @ApiResponse(responseCode = "401", description = "Chave de API ausente ou inválida"),
            @ApiResponse(responseCode = "403", description = "Sem permissão para deletar runas"),
            @ApiResponse(responseCode = "404", description = "Runa não encontrada"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado")
    })
    public ResponseEntity<Void> delete(

            @Parameter(description = "ID da runa", example = "1")
            @PathVariable Long id
    ) {

        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        repository.deleteById(id);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/efeito")
    @Operation(
            summary = "Buscar runas por efeito",
            description = """
                    Consulta personalizada que busca runas utilizando parte do efeito informado.

                    A busca ignora letras maiúsculas e minúsculas.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Busca realizada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Parâmetros inválidos"),
            @ApiResponse(responseCode = "404", description = "Nenhuma runa encontrada"),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido"),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado")
    })
    public ResponseEntity<PagedModel<EntityModel<Runa>>> findByEfeito(

            @Parameter(description = "Efeito da runa", example = "cura")
            @RequestParam String efeito,

            @ParameterObject Pageable pageable
    ) {

        return ResponseEntity.ok(
                assembler.toModel(
                        repository.findByEfeitoContainingIgnoreCase(efeito, pageable)
                )
        );
    }
}