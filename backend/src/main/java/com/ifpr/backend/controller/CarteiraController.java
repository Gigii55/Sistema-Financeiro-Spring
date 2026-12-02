
package com.ifpr.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.backend.entity.Carteira;
import com.ifpr.backend.service.AutenticacaoService;
import com.ifpr.backend.service.CarteiraService;

import jakarta.validation.Valid;

@Tag(name = "Carteiras")
@RestController
@RequestMapping("/carteiras")
public class CarteiraController {

  @Autowired
  private CarteiraService service;

  @Autowired
  private AutenticacaoService autenticacaoService;

  @Operation(summary = "Criar carteira", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
  @PostMapping
  public Carteira inserir(@Valid @RequestBody Carteira carteira) {
    return service.inserir(carteira, autenticacaoService.usuarioId());
  }

  @Operation(summary = "Atualizar carteira", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
  @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
  @ApiResponse(responseCode = "404", description = "Recurso não encontrado", content = @Content)
  @PutMapping
  public Carteira alterar(@Valid @RequestBody Carteira carteira) {
    return service.alterar(carteira, autenticacaoService.usuarioId());
  }

  @Operation(summary = "Listar carteiras acessíveis", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @GetMapping
  public List<Carteira> listarTodos() {
    return service.listarTodos(autenticacaoService.usuarioId());
  }

  @Operation(summary = "Consultar carteira por UUID", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
  @ApiResponse(responseCode = "404", description = "Recurso não encontrado", content = @Content)
  @GetMapping("/{id}")
  public Carteira buscarPorId(@PathVariable UUID id) {
    return service.buscarPorId(id, autenticacaoService.usuarioId());
  }

  @Operation(summary = "Remover carteira", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
  @ApiResponse(responseCode = "404", description = "Recurso não encontrado", content = @Content)
  @DeleteMapping("/{id}")
  public void remover(@PathVariable UUID id) {
    service.remover(id, autenticacaoService.usuarioId());
  }
}
