package com.senac.Shadowhunters.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

@RestControllerAdvice
public class GerenciadorDeErros {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroPadronizado> tratarErroValidacao(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> campos = new LinkedHashMap<>();

        ex.getBindingResult().getFieldErrors().forEach(erro ->
                campos.put(erro.getField(), erro.getDefaultMessage())
        );

        return construirResposta(
                HttpStatus.BAD_REQUEST,
                "Dados inválidos enviados na requisição.",
                request.getRequestURI(),
                campos
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroPadronizado> tratarJsonInvalido(HttpMessageNotReadableException ex, HttpServletRequest request) {
        return construirResposta(
                HttpStatus.BAD_REQUEST,
                "O corpo da requisição está inválido ou possui formato JSON incorreto.",
                request.getRequestURI(),
                null
        );
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErroPadronizado> tratarViolacaoDeConstraint(ConstraintViolationException ex, HttpServletRequest request) {
        return construirResposta(
                HttpStatus.BAD_REQUEST,
                "Um ou mais parâmetros informados são inválidos.",
                request.getRequestURI(),
                null
        );
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<ErroPadronizado> tratarNaoEncontrado(NoSuchElementException ex, HttpServletRequest request) {
        return construirResposta(
                HttpStatus.NOT_FOUND,
                "O recurso solicitado não foi encontrado.",
                request.getRequestURI(),
                null
        );
    }


    @ExceptionHandler(ConflitoDeNomeException.class)
    public ResponseEntity<ErroPadronizado> tratarConflitoDeNome(ConflitoDeNomeException ex, HttpServletRequest request) {
        return construirResposta(
                HttpStatus.CONFLICT,
                ex.getMessage(),
                request.getRequestURI(),
                null
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroPadronizado> tratarErroIntegridade(DataIntegrityViolationException ex, HttpServletRequest request) {
        return construirResposta(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "O dado enviado viola uma regra de integridade do banco de dados.",
                request.getRequestURI(),
                null
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroPadronizado> tratarErroGenerico(Exception ex, HttpServletRequest request) {
        return construirResposta(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Erro interno inesperado no servidor.",
                request.getRequestURI(),
                null
        );
    }

    private ResponseEntity<ErroPadronizado> construirResposta(
            HttpStatus status,
            String mensagem,
            String path,
            Map<String, String> campos
    ) {
        ErroPadronizado erro = new ErroPadronizado(
                LocalDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                mensagem,
                path,
                campos
        );

        return ResponseEntity.status(status).body(erro);
    }
}
