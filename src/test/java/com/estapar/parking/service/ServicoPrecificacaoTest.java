package com.estapar.parking.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ServicoPrecificacaoTest {

    private final ServicoPrecificacao pricingService = new ServicoPrecificacao();

    @ParameterizedTest
    @CsvSource({
            "0, 0.90",
            "24.9, 0.90",
            "25, 1.00",
            "49.9, 1.00",
            "50, 1.10",
            "74.9, 1.10",
            "75, 1.25",
            "99.9, 1.25",
            "100, 1.25"
    })
    void multiplicadorPorOcupacao(double occupancy, String expectedMultiplier) {
        assertThat(pricingService.multiplicadorPorOcupacao(occupancy))
                .isEqualByComparingTo(new BigDecimal(expectedMultiplier));
    }

    @Test
    void appliedPriceAppliesDiscountBelow25Percent() {
        BigDecimal price = pricingService.precoAplicado(new BigDecimal("10.00"), 10);
        assertThat(price).isEqualByComparingTo("9.00");
    }

    @Test
    void appliedPriceAppliesSurchargeAt80Percent() {
        BigDecimal price = pricingService.precoAplicado(new BigDecimal("10.00"), 80);
        assertThat(price).isEqualByComparingTo("12.50");
    }

    @Test
    void firstThirtyMinutesAreFree() {
        BigDecimal charge = pricingService.calcularCobranca(new BigDecimal("10.00"), Duration.ofMinutes(30));
        assertThat(charge).isEqualByComparingTo("0.00");
    }

    @Test
    void chargesFullFirstHourJustAfterFreeWindow() {
        BigDecimal charge = pricingService.calcularCobranca(new BigDecimal("10.00"), Duration.ofMinutes(31));
        assertThat(charge).isEqualByComparingTo("10.00");
    }

    @Test
    void roundsUpPartialHoursAfterFreeWindow() {
        BigDecimal charge = pricingService.calcularCobranca(new BigDecimal("10.00"), Duration.ofMinutes(61));
        assertThat(charge).isEqualByComparingTo("10.00");
    }

    @Test
    void chargesExactMultipleOfHours() {
        BigDecimal charge = pricingService.calcularCobranca(new BigDecimal("10.00"), Duration.ofMinutes(120));
        assertThat(charge).isEqualByComparingTo("20.00");
    }

    @Test
    void negativeMinutesThrowsException() {
        assertThatThrownBy(() ->
                pricingService.calcularCobranca(new BigDecimal("10.00"), Duration.ofMinutes(-5)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
