package com.senac.Shadowhunters.Controller;

import com.senac.Shadowhunters.model.Arma;
import com.senac.Shadowhunters.exception.ConflitoDeNomeException;
import com.senac.Shadowhunters.service.IdempotencyService;
import com.senac.Shadowhunters.repository.ArmaRepository;
import io.swagger.v3.oas.annotations.Operation;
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
@RequestMapping("/armas")
@Tag(name = "Arma", description = "Gerenciamento de armas utilizadas pelos personagens")
public class ArmaController {

    @Autowired
    private ArmaRepository repository;

    @Autowired
    private IdempotencyService idempotencyService;

    @Autowired
    private PagedResourcesAssembler<Arma> assembler;

    @GetMapping
    @Operation(
            summary = "Listar armas",
            description = "Retorna a listagem paginada de armas cadastradas na API."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Armas listadas com sucesso"),
            @ApiResponse(responseCode = "500", description = "Erro interno no servidor")
    })
    public ResponseEntity<PagedModel<EntityModel<Arma>>> findAll(@ParameterObject Pageable pageable) {
        Page<Arma> armas = repository.findAll(pageable);
        return ResponseEntity.ok(assembler.toModel(armas, this::toModel));
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Buscar arma por ID",
            description = "Retorna os dados de uma arma específica a partir do seu identificador."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Arma encontrada"),
            @ApiResponse(responseCode = "404", description = "Arma não encontrada"),
            @ApiResponse(responseCode = "500", description = "Erro interno no servidor")
    })
    public ResponseEntity<EntityModel<Arma>> findById(@PathVariable Long id) {
        return repository.findById(id)
                .map(arma -> ResponseEntity.ok(toModel(arma)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @SecurityRequirement(name = "ApiKeyAuth")
    @Operation(
            summary = "Cadastrar arma",
            description = "Cria uma nova arma. O campo id não deve ser enviado. É obrigatório informar o header X-Idempotency-Key para evitar processamento duplicado."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Arma criada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos, ID enviado no cadastro ou header X-Idempotency-Key ausente"),
            @ApiResponse(responseCode = "409", description = "Chave idempotente já utilizada com corpo diferente ou nome duplicado"),
            @ApiResponse(responseCode = "422", description = "Erro de integridade dos dados"),
            @ApiResponse(responseCode = "500", description = "Erro interno no servidor")
    })
    public ResponseEntity<?> create(
            @RequestHeader(value = "X-Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody Arma arma
    ) {
        return idempotencyService.executar(idempotencyKey, arma, () -> {
            if (arma.getId() != null) {
                return ResponseEntity.badRequest()
                        .body("Erro: O campo 'id' não deve ser enviado no cadastro. Ele é gerado automaticamente pelo sistema.");
            }

            if (repository.existsByNomeIgnoreCase(arma.getNome())) {
                throw new ConflitoDeNomeException("Já existe uma arma cadastrada com esse nome.");
            }

            Arma saved = repository.save(arma);
            return ResponseEntity.status(HttpStatus.CREATED).body(toModel(saved));
        });
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name = "ApiKeyAuth")
    @Operation(
            summary = "Atualizar arma",
            description = "Atualiza os dados de uma arma existente."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Arma atualizada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "404", description = "Arma não encontrada"),
            @ApiResponse(responseCode = "422", description = "Erro de integridade dos dados"),
            @ApiResponse(responseCode = "500", description = "Erro interno no servidor")
    })
    public ResponseEntity<EntityModel<Arma>> update(@PathVariable Long id, @Valid @RequestBody Arma newA) {
        return repository.findById(id).map(arma -> {
            arma.setNome(newA.getNome());
            arma.setTipoMaterial(newA.getTipoMaterial());
            return ResponseEntity.ok(toModel(repository.save(arma)));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @SecurityRequirement(name = "ApiKeyAuth")
    @Operation(
            summary = "Deletar arma",
            description = "Remove uma arma cadastrada pelo seu identificador."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Arma deletada com sucesso"),
            @ApiResponse(responseCode = "404", description = "Arma não encontrada"),
            @ApiResponse(responseCode = "500", description = "Erro interno no servidor")
    })
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (repository.existsById(id)) {
            repository.deleteById(id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/material")
    @Operation(
            summary = "Buscar armas por material",
            description = "Consulta personalizada que retorna armas filtradas pelo tipo de material."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Consulta realizada com sucesso"),
            @ApiResponse(responseCode = "500", description = "Erro interno no servidor")
    })
    public ResponseEntity<PagedModel<EntityModel<Arma>>> findByMaterial(
            @RequestParam String material,
            @ParameterObject Pageable pageable
    ) {
        Page<Arma> armas = repository.findByTipoMaterialContainingIgnoreCase(material, pageable);
        return ResponseEntity.ok(assembler.toModel(armas, this::toModel));
    }

    private EntityModel<Arma> toModel(Arma arma) {
        return EntityModel.of(arma,
                linkTo(methodOn(ArmaController.class).findById(arma.getId())).withSelfRel(),
                linkTo(methodOn(ArmaController.class).findAll(Pageable.unpaged())).withRel("lista"),
                linkTo(methodOn(ArmaController.class).update(arma.getId(), arma)).withRel("update"),
                linkTo(methodOn(ArmaController.class).delete(arma.getId())).withRel("delete")
        );
    }
}
