
package com.ifpr.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springdoc.core.annotations.ParameterObject;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.backend.entity.Transacao;
import com.ifpr.backend.entity.enums.TipoTransacao;
import com.ifpr.backend.service.AutenticacaoService;
import com.ifpr.backend.service.TransacaoService;
import com.ifpr.backend.service.RelatorioFinanceiroService;

import jakarta.validation.Valid;

@Tag(name = "Transações")
@RestController
@RequestMapping("/transacoes")
public class TransacaoController {

  @Autowired
  private TransacaoService service;

  @Autowired
  private AutenticacaoService autenticacaoService;

  @Autowired
  private RelatorioFinanceiroService relatorioFinanceiroService;

  @Operation(summary = "Criar transação", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
  @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
  @ApiResponse(responseCode = "404", description = "Recurso não encontrado", content = @Content)
  @PostMapping
  public Transacao inserir(@Valid @RequestBody Transacao transacao) {
    return service.inserir(transacao, autenticacaoService.usuarioId());
  }

  @Operation(summary = "Atualizar transação", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
  @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
  @ApiResponse(responseCode = "404", description = "Recurso não encontrado", content = @Content)
  @PutMapping
  public Transacao alterar(@Valid @RequestBody Transacao transacao) {
    return service.alterar(transacao, autenticacaoService.usuarioId());
  }

  @Operation(summary = "Listar transações acessíveis", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @GetMapping
  public List<Transacao> listarTodos() {
    return service.listarTodos(autenticacaoService.usuarioId());
  }

  @Operation(summary = "Consultar transação por ID", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
  @ApiResponse(responseCode = "404", description = "Recurso não encontrado", content = @Content)
  @GetMapping("/{id}")
  public Transacao buscarPorId(@PathVariable Long id) {
    return service.buscarPorId(id, autenticacaoService.usuarioId());
  }

  @Operation(summary = "Remover transação", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "204", description = "Operação concluída, sem corpo", content = @Content)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
  @ApiResponse(responseCode = "404", description = "Recurso não encontrado", content = @Content)
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> remover(@PathVariable Long id) {
    service.remover(id, autenticacaoService.usuarioId());
    return ResponseEntity.noContent().build();
  }

  @Operation(summary = "Filtrar por tipo", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
  @GetMapping("/filtro")
  public ResponseEntity<List<Transacao>> buscarPorTipo( @RequestParam TipoTransacao tipo) {

    Long usuarioId = autenticacaoService.usuarioId();

    return ResponseEntity.ok(service.buscarPorTipo(usuarioId, tipo));
  }

  @Operation(summary = "Filtrar por categoria", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
  @GetMapping("/filtro-categoria")
  public ResponseEntity<List<Transacao>> buscarPorCategoria(@RequestParam Long categoriaId) {

    Long usuarioId = autenticacaoService.usuarioId();

    return ResponseEntity.ok(service.buscarPorCategoria(usuarioId, categoriaId));
  }

  @Operation(summary = "Filtrar por período", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
  @GetMapping("/filtro-periodo")
  public ResponseEntity<List<Transacao>> buscarPorPeriodo(@RequestParam LocalDate dataInicio,@RequestParam LocalDate dataFim) {

    Long usuarioId = autenticacaoService.usuarioId();

    return ResponseEntity.ok(service.buscarPorPeriodo(usuarioId, dataInicio, dataFim));
  }

  @Operation(summary = "Listar transações com paginação", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
  @GetMapping("/paginado")
  public ResponseEntity<Page<Transacao>> buscarPaginado(@RequestParam(required = false) UUID carteiraId,@ParameterObject Pageable pageable) {

    Long usuarioId = autenticacaoService.usuarioId();

    return ResponseEntity.ok(service.buscarPaginado(usuarioId, carteiraId, pageable));
  }

  @Operation(summary = "Exportar relatório em PDF", security = @SecurityRequirement(name = "bearerAuth"), tags = "Relatórios")
  @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
  @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
  @GetMapping(value = "/relatorio", produces = MediaType.APPLICATION_PDF_VALUE)
  public ResponseEntity<byte[]> exportarRelatorio(
      @RequestParam(required = false) UUID carteiraId,
      @RequestParam(required = false) TipoTransacao tipo,
      @RequestParam(required = false) Long categoriaId,
      @RequestParam(required = false) LocalDate dataInicio,
      @RequestParam(required = false) LocalDate dataFim) {
    byte[] pdf = relatorioFinanceiroService.gerar(autenticacaoService.usuarioId(), carteiraId, tipo,
      categoriaId, dataInicio, dataFim);

    return ResponseEntity.ok()
      .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=relatorio-financeiro.pdf")
      .contentLength(pdf.length)
      .body(pdf);
  }
}
