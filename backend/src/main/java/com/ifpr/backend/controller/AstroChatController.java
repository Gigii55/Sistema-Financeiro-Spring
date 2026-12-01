package com.ifpr.backend.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.backend.dto.AstroChatRequestDTO;
import com.ifpr.backend.dto.AstroChatResponseDTO;
import com.ifpr.backend.service.AutenticacaoService;
import com.ifpr.backend.service.GeminiService;

import jakarta.validation.Valid;

@RestController
public class AstroChatController {

  private final GeminiService geminiService;
  private final AutenticacaoService autenticacaoService;

  public AstroChatController(GeminiService geminiService, AutenticacaoService autenticacaoService) {
    this.geminiService = geminiService;
    this.autenticacaoService = autenticacaoService;
  }

  @PostMapping("/astro-chat")
  public AstroChatResponseDTO conversar(@Valid @RequestBody AstroChatRequestDTO requisicao) {
    return new AstroChatResponseDTO(geminiService.conversar(autenticacaoService.usuarioId(), requisicao));
  }
}
