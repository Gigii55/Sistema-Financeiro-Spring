package com.ifpr.backend.dto;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record AnaliseFinanceiraRequestDTO(
    UUID carteiraId,
    @NotNull(message = "Informe a data inicial.") LocalDate dataInicio,
    @NotNull(message = "Informe a data final.") LocalDate dataFim) {
}
