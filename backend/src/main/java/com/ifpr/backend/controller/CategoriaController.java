package com.ifpr.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import com.ifpr.backend.service.AutenticacaoService;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.backend.entity.Categoria;
import com.ifpr.backend.service.CategoriaService;

import jakarta.validation.Valid;

@Tag(name = "Categorias")
@RestController
@RequestMapping("/categorias")
public class CategoriaController {

    @Autowired
    private CategoriaService service;

    @Autowired
    private AutenticacaoService autenticacao;

    @Operation(summary = "Criar categoria", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
    @ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
    @PostMapping
    public Categoria inserir(@Valid @RequestBody Categoria categoria) {
        return service.inserir(categoria);
    }

    @Operation(summary = "Atualizar categoria", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
    @ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
    @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
    @ApiResponse(responseCode = "404", description = "Recurso não encontrado", content = @Content)
    @PutMapping
    public Categoria alterar(@Valid @RequestBody Categoria categoria) {
        return service.alterar(categoria);
    }

   @Operation(summary = "Listar categorias visíveis", security = @SecurityRequirement(name = "bearerAuth"))
   @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
   @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
   @GetMapping
    public List<Categoria> listarTodos() {
    return service.listarTodos(autenticacao.usuarioId());
    }

    @Operation(summary = "Consultar categoria por ID", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
    @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
    @ApiResponse(responseCode = "404", description = "Recurso não encontrado", content = @Content)
    @GetMapping("/{id}")
    public Categoria buscarPorId(@PathVariable("id") Long id) {
        return service.buscarPorId(id);
    }

    @Operation(summary = "Remover categoria", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
    @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
    @ApiResponse(responseCode = "404", description = "Recurso não encontrado", content = @Content)
    @DeleteMapping("/{id}")
    public void remover(@PathVariable("id") Long id) {
        service.remover(id);
    }
}
