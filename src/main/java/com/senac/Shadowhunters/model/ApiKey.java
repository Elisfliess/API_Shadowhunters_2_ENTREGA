package com.senac.Shadowhunters.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

@Entity
public class ApiKey {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(example = "1")
    private Long id;

    @NotBlank(message = "O nome do usuário é obrigatório.")
    @Schema(example = "Isabella Avelina")
    private String nomeUsuario;

    @Column(nullable = false, unique = true)
    @Schema(example = "7f6d2c7a-91a7-43b4-a85e-8ad84d9e8f80")
    private String chave;

    @NotNull(message = "O nível de acesso é obrigatório.")
    @Enumerated(EnumType.STRING)
    @Schema(example = "ADMIN")
    private NivelAcesso nivelAcesso;

    @Column(nullable = false)
    @Schema(example = "true")
    private boolean ativa = true;

    @Column(nullable = false)
    private LocalDateTime criadaEm = LocalDateTime.now();

    public ApiKey() {
    }

    public ApiKey(String nomeUsuario, String chave, NivelAcesso nivelAcesso) {
        this.nomeUsuario = nomeUsuario;
        this.chave = chave;
        this.nivelAcesso = nivelAcesso;
        this.ativa = true;
        this.criadaEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getNomeUsuario() {
        return nomeUsuario;
    }

    public void setNomeUsuario(String nomeUsuario) {
        this.nomeUsuario = nomeUsuario;
    }

    public String getChave() {
        return chave;
    }

    public void setChave(String chave) {
        this.chave = chave;
    }

    public NivelAcesso getNivelAcesso() {
        return nivelAcesso;
    }

    public void setNivelAcesso(NivelAcesso nivelAcesso) {
        this.nivelAcesso = nivelAcesso;
    }

    public boolean isAtiva() {
        return ativa;
    }

    public void setAtiva(boolean ativa) {
        this.ativa = ativa;
    }

    public LocalDateTime getCriadaEm() {
        return criadaEm;
    }

    public void setCriadaEm(LocalDateTime criadaEm) {
        this.criadaEm = criadaEm;
    }
}
