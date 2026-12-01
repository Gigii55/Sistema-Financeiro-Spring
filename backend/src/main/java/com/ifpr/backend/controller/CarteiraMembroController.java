package com.ifpr.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.backend.entity.CarteiraMembro;
import com.ifpr.backend.service.CarteiraMembroService;

@Tag(name = "Compartilhamento")
@RestController
@RequestMapping("/carteira-membros")
public class CarteiraMembroController {

    @Autowired
    private CarteiraMembroService service;

    @Operation(summary = "Listar membros de uma carteira", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
    @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
    @ApiResponse(responseCode = "404", description = "Recurso não encontrado", content = @Content)
    @GetMapping("/carteira/{carteiraId}")
    public List<CarteiraMembro> buscarMembrosDaCarteira(@PathVariable UUID carteiraId) {
        return service.buscarMembrosDaCarteira(carteiraId);
    }
}
