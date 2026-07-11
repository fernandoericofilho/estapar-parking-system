package com.estapar.parking.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class DtoReceita {
    private BigDecimal amount;
    private String currency = "BRL";
    private LocalDateTime timestamp;
}
