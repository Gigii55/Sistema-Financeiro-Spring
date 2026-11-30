package com.ifpr.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AnaliseFinanceiraResponseDTO(
    String analise,
    BigDecimal totalReceitas,
    BigDecimal totalDespesas,
    BigDecimal saldo,
    LocalDate dataInicio,
    LocalDate dataFim,
    String modelo) {
}
