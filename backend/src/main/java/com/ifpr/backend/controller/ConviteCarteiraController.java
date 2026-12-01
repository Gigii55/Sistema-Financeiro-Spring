
package com.ifpr.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.backend.entity.ConviteCarteira;
import com.ifpr.backend.service.AutenticacaoService;
import com.ifpr.backend.service.ConviteCarteiraService;


@Tag(name = "Compartilhamento")
@RestController
@RequestMapping("/convites")
public class ConviteCarteiraController {

  @Autowired
  private ConviteCarteiraService service;

  @Autowired
  private AutenticacaoService autenticacaoService;

  @Operation(summary = "Convidar por e-mail", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
  @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
  @ApiResponse(responseCode = "404", description = "Recurso não encontrado", content = @Content)
  @PostMapping("/carteira/{carteiraId}")
  public ConviteCarteira enviarConvite(@PathVariable UUID carteiraId,@Valid @RequestBody EnviarConvite dados) {
    Long usuarioId = autenticacaoService.usuarioId();
    return service.enviarConvite(carteiraId, dados.email(), usuarioId);
  }

  @Operation(summary = "Listar convites pendentes", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @GetMapping("/pendentes")
  public List<ConviteCarteira> listarPendentes() {

    Long usuarioId = autenticacaoService.usuarioId();

    return service.listarPendentes(usuarioId);
  }

  @Operation(summary = "Aceitar convite", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "204", description = "Operação concluída, sem corpo", content = @Content)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
  @ApiResponse(responseCode = "404", description = "Recurso não encontrado", content = @Content)
  @PostMapping("/{id}/aceitar")
  public ResponseEntity<Void> aceitar(@PathVariable Long id) {

    Long usuarioId = autenticacaoService.usuarioId();

    service.aceitarConvite(id, usuarioId);

    return ResponseEntity.noContent().build();
  }

  @Operation(summary = "Recusar convite", security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponse(responseCode = "204", description = "Operação concluída, sem corpo", content = @Content)
  @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
  @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
  @ApiResponse(responseCode = "404", description = "Recurso não encontrado", content = @Content)
  @PostMapping("/{id}/recusar")
  public ResponseEntity<Void> recusar(@PathVariable Long id) {

    Long usuarioId = autenticacaoService.usuarioId();

    service.recusarConvite(id, usuarioId);

    return ResponseEntity.noContent().build();
  }
  public record EnviarConvite(@NotBlank @Email @Size(max = 150) String email) {}
}
