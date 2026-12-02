package com.ifpr.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import io.swagger.v3.oas.annotations.media.Schema;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.backend.service.RecuperacaoSenhaService;


@Tag(name = "Recuperação de senha")
@RestController
@RequestMapping("/recuperacao-senha")
public class RecuperacaoSenhaController {

    @Autowired
    private RecuperacaoSenhaService service;


    @Operation(summary = "Solicitar link de redefinição")
    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
    @ApiResponse(responseCode = "429", description = "Limite de requisições atingido", content = @Content)
    @PostMapping("/solicitar")
    public ResponseEntity<String> solicitar(@RequestBody Solicitacao dados) {
        service.solicitarRecuperacao(dados.email());
        return ResponseEntity.ok("Caso o e-mail esteja cadastrado, você receberá as instruções.");
    }


    @Operation(summary = "Redefinir senha com token de uso único")
    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
    @ApiResponse(responseCode = "429", description = "Limite de requisições atingido", content = @Content)
    @PostMapping("/redefinir")
    public ResponseEntity<String> redefinir(@RequestBody Redefinicao dados) {
        try {
            service.redefinirSenha(dados.token(), dados.novaSenha());

            return ResponseEntity.ok("Senha redefinida com sucesso.");
        }
        catch (ResponseStatusException erro) {

            return ResponseEntity.status(erro.getStatusCode()).body(erro.getReason());
        }
    }
    public record Solicitacao(@Schema(description = "E-mail da conta", maxLength = 150) String email) {}

    public record Redefinicao(
            @Schema(description = "Token recebido no link de recuperação") String token,
            @Schema(accessMode = Schema.AccessMode.WRITE_ONLY, minLength = 6) String novaSenha) {}
}
