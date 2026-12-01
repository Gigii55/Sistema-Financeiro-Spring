
package com.ifpr.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.ifpr.backend.service.AutenticacaoService;
import com.ifpr.backend.service.EventoTempoRealService;


@Tag(name = "Tempo real")
@RestController
@RequestMapping("/eventos")
public class EventoTempoRealController {

  @Autowired
  private EventoTempoRealService service;

  @Autowired
  private AutenticacaoService autenticacaoService;

  @Operation(summary = "Abrir fluxo autenticado de eventos SSE", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída", content = @Content(mediaType = MediaType.TEXT_EVENT_STREAM_VALUE,
      schema = @io.swagger.v3.oas.annotations.media.Schema(type = "string")))
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @GetMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public SseEmitter conectar() {

    Long usuarioId = autenticacaoService.usuarioId();

    return service.conectar(usuarioId);
  }
}
