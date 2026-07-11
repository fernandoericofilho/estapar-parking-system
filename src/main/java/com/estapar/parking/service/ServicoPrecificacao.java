package com.estapar.parking.service;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;

@Service
public class ServicoPrecificacao {

    private static final BigDecimal DISCOUNT_LOW = new BigDecimal("0.90");
    private static final BigDecimal NORMAL = new BigDecimal("1.00");
    private static final BigDecimal SURCHARGE_MEDIUM = new BigDecimal("1.10");
    private static final BigDecimal SURCHARGE_HIGH = new BigDecimal("1.25");

    private static final long FREE_MINUTES = 30;

    /**
     * Occupancy-based multiplier applied to precoBase at the moment a veiculo takes a vaga.
     */
    public BigDecimal multiplicadorPorOcupacao(double occupancyPercentage) {
        if (occupancyPercentage < 25) {
            return DISCOUNT_LOW;
        } else if (occupancyPercentage < 50) {
            return NORMAL;
        } else if (occupancyPercentage < 75) {
            return SURCHARGE_MEDIUM;
        } else {
            return SURCHARGE_HIGH;
        }
    }

    public BigDecimal precoAplicado(BigDecimal precoBase, double occupancyPercentage) {
        return precoBase.multiply(multiplicadorPorOcupacao(occupancyPercentage))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * First 30 minutes are free. After that, a fixed hourly rate applies,
     * charged for the first hour and rounded up for any partial hour.
     */
    public BigDecimal calcularCobranca(BigDecimal precoAplicado, Duration duration) {
        long minutes = duration.toMinutes();
        if (minutes < 0) {
            throw new IllegalArgumentException("Duration cannot be negative: " + minutes + " minutes");
        }
        if (minutes <= FREE_MINUTES) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        long billableMinutes = minutes - FREE_MINUTES;
        long hours = (long) Math.ceil(billableMinutes / 60.0);
        return precoAplicado.multiply(BigDecimal.valueOf(hours)).setScale(2, RoundingMode.HALF_UP);
    }
}
