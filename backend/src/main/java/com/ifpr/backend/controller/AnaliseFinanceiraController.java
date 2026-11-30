package com.ifpr.backend.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.backend.dto.AnaliseFinanceiraRequestDTO;
import com.ifpr.backend.dto.AnaliseFinanceiraResponseDTO;
import com.ifpr.backend.service.AutenticacaoService;
import com.ifpr.backend.service.GeminiService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/analise-financeira")
public class AnaliseFinanceiraController {

  private final GeminiService geminiService;
  private final AutenticacaoService autenticacaoService;

  public AnaliseFinanceiraController(GeminiService geminiService, AutenticacaoService autenticacaoService) {
    this.geminiService = geminiService;
    this.autenticacaoService = autenticacaoService;
  }

  @PostMapping
  public AnaliseFinanceiraResponseDTO analisar(@Valid @RequestBody AnaliseFinanceiraRequestDTO requisicao) {
    return geminiService.analisar(autenticacaoService.usuarioId(), requisicao);
  }
}
