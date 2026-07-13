package com.estapar.parking.controller.response;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response object para a API de receita.
 * Específico do controller, retornado como resposta HTTP.
 */
@Data
@AllArgsConstructor
public class RevenueResponse {
    private BigDecimal amount;
    private String currency;
    private LocalDateTime timestamp;
}
