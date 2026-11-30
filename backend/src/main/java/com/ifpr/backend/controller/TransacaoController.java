
package com.ifpr.backend.controller;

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

@RestController
@RequestMapping("/transacoes")
public class TransacaoController {

  @Autowired
  private TransacaoService service;

  @Autowired
  private AutenticacaoService autenticacaoService;

  @Autowired
  private RelatorioFinanceiroService relatorioFinanceiroService;

  @PostMapping
  public Transacao inserir(@Valid @RequestBody Transacao transacao) {
    return service.inserir(transacao, autenticacaoService.usuarioId());
  }

  @PutMapping
  public Transacao alterar(@Valid @RequestBody Transacao transacao) {
    return service.alterar(transacao, autenticacaoService.usuarioId());
  }

  @GetMapping
  public List<Transacao> listarTodos() {
    return service.listarTodos(autenticacaoService.usuarioId());
  }

  @GetMapping("/{id}")
  public Transacao buscarPorId(@PathVariable Long id) {
    return service.buscarPorId(id, autenticacaoService.usuarioId());
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> remover(@PathVariable Long id) {
    service.remover(id, autenticacaoService.usuarioId());
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/filtro")
  public ResponseEntity<List<Transacao>> buscarPorTipo( @RequestParam TipoTransacao tipo) {

    Long usuarioId = autenticacaoService.usuarioId();

    return ResponseEntity.ok(service.buscarPorTipo(usuarioId, tipo));
  }

  @GetMapping("/filtro-categoria")
  public ResponseEntity<List<Transacao>> buscarPorCategoria(@RequestParam Long categoriaId) {

    Long usuarioId = autenticacaoService.usuarioId();

    return ResponseEntity.ok(service.buscarPorCategoria(usuarioId, categoriaId));
  }

  @GetMapping("/filtro-periodo")
  public ResponseEntity<List<Transacao>> buscarPorPeriodo(@RequestParam LocalDate dataInicio,@RequestParam LocalDate dataFim) {

    Long usuarioId = autenticacaoService.usuarioId();

    return ResponseEntity.ok(service.buscarPorPeriodo(usuarioId, dataInicio, dataFim));
  }

  @GetMapping("/paginado")
  public ResponseEntity<Page<Transacao>> buscarPaginado(@RequestParam(required = false) UUID carteiraId,Pageable pageable) {

    Long usuarioId = autenticacaoService.usuarioId();

    return ResponseEntity.ok(service.buscarPaginado(usuarioId, carteiraId, pageable));
  }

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
