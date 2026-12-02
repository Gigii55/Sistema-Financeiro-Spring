package com.ifpr.backend.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AstroChatRequestDTO(
  @NotBlank @Size(max = MAX_MENSAGEM) String mensagem,
  @Size(max = 4) List<@NotNull @Valid Turno> historico
) {
  public static final int MAX_MENSAGEM = 1000;
  public static final int MAX_RESPOSTA = 4000;

  public AstroChatRequestDTO {
    if (historico == null) {
      historico = List.of();
    }
  }

  public record Turno(
    @NotBlank @Size(max = MAX_MENSAGEM) String pergunta,
    @NotBlank @Size(max = MAX_RESPOSTA) String resposta
  ) {}
}
