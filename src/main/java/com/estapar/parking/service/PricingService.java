package com.estapar.parking.service;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;

@Service
public class PricingService {

    // Regra de preço dinâmico conforme enunciado:
    // - Lotação < 25%: desconto de 10%
    // - Lotação < 50%: sem desconto/surcharge (0%)
    // - Lotação < 75%: surcharge de 10%
    // - Lotação >= 75%: surcharge de 25%
    private static final BigDecimal DISCOUNT_LOW = new BigDecimal("0.90");
    private static final BigDecimal NORMAL = new BigDecimal("1.00");
    private static final BigDecimal SURCHARGE_MEDIUM = new BigDecimal("1.10");
    private static final BigDecimal SURCHARGE_HIGH = new BigDecimal("1.25");

    // Requisito: Primeiros 30 minutos são grátis
    private static final long FREE_MINUTES = 30;

    /**
     * Calcula multiplicador de preço baseado na ocupação do setor.
     * Implementa a regra de preço dinâmico do desafio Estapar.
     */
    public BigDecimal multiplierForOccupancy(double occupancyPercentage) {
        // Lotação menor que 25%: desconto de 10%
        if (occupancyPercentage < 25) {
            return DISCOUNT_LOW;
        }
        // Lotação entre 25% e 50%: preço normal
        else if (occupancyPercentage < 50) {
            return NORMAL;
        }
        // Lotação entre 50% e 75%: surcharge de 10%
        else if (occupancyPercentage < 75) {
            return SURCHARGE_MEDIUM;
        }
        // Lotação entre 75% e 100%: surcharge de 25%
        else {
            return SURCHARGE_HIGH;
        }
    }

    public BigDecimal appliedPrice(BigDecimal basePrice, double occupancyPercentage) {
        return basePrice.multiply(multiplierForOccupancy(occupancyPercentage))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calcula a cobrança conforme requisitos do enunciado:
     * - Primeiros 30 minutos são GRÁTIS
     * - Após 30 minutos, cobra tarifa fixa por hora
     * - Arredonda para cima qualquer fração de hora
     */
    public BigDecimal calculateCharge(BigDecimal appliedPrice, Duration duration) {
        long minutes = duration.toMinutes();

        // Validação: rejeita durações negativas (possível erro de timezone)
        if (minutes < 0) {
            throw new IllegalArgumentException("Duration cannot be negative: " + minutes + " minutes");
        }

        // Requisito: primeiros 30 minutos grátis
        if (minutes <= FREE_MINUTES) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        // Requisito: após 30 min, cobre tarifa por hora (arredondando para cima)
        long billableMinutes = minutes - FREE_MINUTES;
        long hours = (long) Math.ceil(billableMinutes / 60.0);
        return appliedPrice.multiply(BigDecimal.valueOf(hours)).setScale(2, RoundingMode.HALF_UP);
    }
}
