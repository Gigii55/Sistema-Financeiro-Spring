package com.ifpr.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.backend.dto.AstroChatRequestDTO;
import com.ifpr.backend.dto.AstroChatResponseDTO;
import com.ifpr.backend.service.AutenticacaoService;
import com.ifpr.backend.service.GeminiService;

import jakarta.validation.Valid;

@Tag(name = "Astro IA")
@RestController
public class AstroChatController {

  private final GeminiService geminiService;
  private final AutenticacaoService autenticacaoService;

  public AstroChatController(GeminiService geminiService, AutenticacaoService autenticacaoService) {
    this.geminiService = geminiService;
    this.autenticacaoService = autenticacaoService;
  }

  @Operation(summary = "Enviar mensagem ao Astro IA", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
  @ApiResponse(responseCode = "429", description = "Limite de requisições atingido", content = @Content)
  @ApiResponse(responseCode = "502", description = "Erro no serviço externo", content = @Content)
  @ApiResponse(responseCode = "503", description = "Serviço indisponível", content = @Content)
  @ApiResponse(responseCode = "504", description = "Tempo limite do Gemini", content = @Content)
  @PostMapping("/astro-chat")
  public AstroChatResponseDTO conversar(@Valid @RequestBody AstroChatRequestDTO requisicao) {
    return new AstroChatResponseDTO(geminiService.conversar(autenticacaoService.usuarioId(), requisicao));
  }
}
