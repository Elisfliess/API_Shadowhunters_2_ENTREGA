package com.senac.Shadowhunters.Controller;

import com.senac.Shadowhunters.model.ApiKey;
import com.senac.Shadowhunters.model.NivelAcesso;
import com.senac.Shadowhunters.repository.ApiKeyRepository;
import com.senac.Shadowhunters.service.ApiKeyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api-keys")
@Tag(
        name = "Autenticação por Chave de API",
        description = """
                Endpoints responsáveis pela geração, listagem e revogação de chaves de API.

                A autenticação da API utiliza o header X-API-Key. 
                Endpoints sensíveis exigem uma chave válida para permitir acesso.

                Níveis de acesso disponíveis:
                - USUARIO: acesso padrão para consumo da API.
                - ADMIN: acesso administrativo para operações mais sensíveis.
                """
)
public class ApiKeyController {

    @Autowired
    private ApiKeyService service;

    @Autowired
    private ApiKeyRepository repository;

    @PostMapping("/gerar")
    @Operation(
            summary = "Gerar nova chave de API",
            description = """
                    Gera uma nova chave de API para um usuário informado.

                    A chave gerada deverá ser enviada no header X-API-Key para acessar endpoints protegidos,
                    como listagem, atualização, exclusão e demais operações sensíveis.

                    Este endpoint é público para facilitar a criação inicial de uma chave de acesso.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Chave de API criada com sucesso."),
            @ApiResponse(responseCode = "400", description = "Dados inválidos. O nome do usuário não foi informado ou o nível de acesso é inválido."),
            @ApiResponse(responseCode = "409", description = "Conflito. Já existe uma chave ativa para o usuário informado."),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido. Aguarde o tempo informado no header Retry-After."),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado no servidor.")
    })
    public ResponseEntity<ApiKey> gerar(
            @Parameter(
                    description = "Nome do usuário que receberá a chave de API.",
                    example = "Isabella Avelina",
                    required = true
            )
            @RequestParam
            @NotBlank(message = "O nome do usuário é obrigatório.")
            String nomeUsuario,

            @Parameter(
                    description = "Nível de acesso da chave gerada. Valores aceitos: USUARIO ou ADMIN.",
                    example = "USUARIO"
            )
            @RequestParam(defaultValue = "USUARIO")
            NivelAcesso nivelAcesso
    ) {
        ApiKey apiKey = service.gerarChave(nomeUsuario, nivelAcesso);
        return ResponseEntity.status(HttpStatus.CREATED).body(apiKey);
    }

    @GetMapping
    @SecurityRequirement(name = "ApiKeyAuth")
    @Operation(
            summary = "Listar chaves de API",
            description = """
                    Lista as chaves de API cadastradas no sistema de forma paginada.

                    Este endpoint é protegido e exige uma chave válida no header X-API-Key.

                    Exemplo de header:
                    X-API-Key: sua-chave-gerada
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Chaves de API listadas com sucesso."),
            @ApiResponse(responseCode = "400", description = "Parâmetros de paginação inválidos."),
            @ApiResponse(responseCode = "401", description = "Chave de API ausente, inválida ou revogada."),
            @ApiResponse(responseCode = "403", description = "Chave válida, mas sem permissão suficiente para acessar este recurso."),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido. Aguarde o tempo informado no header Retry-After."),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado no servidor.")
    })
    public ResponseEntity<Page<ApiKey>> listar(Pageable pageable) {
        return ResponseEntity.ok(repository.findAll(pageable));
    }

    @DeleteMapping("/{id}/revogar")
    @SecurityRequirement(name = "ApiKeyAuth")
    @Operation(
            summary = "Revogar chave de API",
            description = """
                    Revoga uma chave de API existente pelo ID informado.

                    Após a revogação, a chave deixa de ser válida e não poderá mais ser utilizada
                    para acessar endpoints protegidos.

                    Este endpoint é protegido e exige uma chave válida no header X-API-Key.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Chave de API revogada com sucesso."),
            @ApiResponse(responseCode = "400", description = "ID inválido informado na requisição."),
            @ApiResponse(responseCode = "401", description = "Chave de API ausente, inválida ou revogada."),
            @ApiResponse(responseCode = "403", description = "Chave válida, mas sem permissão suficiente para revogar chaves."),
            @ApiResponse(responseCode = "404", description = "Chave de API não encontrada para o ID informado."),
            @ApiResponse(responseCode = "409", description = "A chave já está revogada ou não pode ser revogada novamente."),
            @ApiResponse(responseCode = "429", description = "Limite de requisições excedido. Aguarde o tempo informado no header Retry-After."),
            @ApiResponse(responseCode = "500", description = "Erro interno inesperado no servidor.")
    })
    public ResponseEntity<ApiKey> revogar(
            @Parameter(
                    description = "ID da chave de API que será revogada.",
                    example = "1",
                    required = true
            )
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(service.revogar(id));
    }
}