package com.estapar.parking.service;

import com.estapar.parking.dto.DtoReceita;
import com.estapar.parking.exception.ExcecaoRecursoNaoEncontrado;
import com.estapar.parking.repository.RepositorioSetor;
import com.estapar.parking.repository.RepositorioVeiculo;
import com.estapar.parking.domain.Setor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicoReceitaTest {

    @Mock
    private RepositorioVeiculo vehicleRepository;

    @Mock
    private RepositorioSetor sectorRepository;

    @InjectMocks
    private ServicoReceita revenueService;

    @Test
    void getRevenueReturnsSumForValidSectorAndDate() {
        Setor setor = new Setor();
        setor.setName("A");

        when(sectorRepository.encontrarPorNome("A")).thenReturn(Optional.of(setor));
        when(vehicleRepository.somarReceitaPorSetorData("A", LocalDate.of(2025, 1, 1)))
                .thenReturn(new BigDecimal("150.50"));

        DtoReceita result = revenueService.obterReceita(LocalDate.of(2025, 1, 1), "A");

        assertThat(result.getAmount()).isEqualByComparingTo("150.50");
        assertThat(result.getCurrency()).isEqualTo("BRL");
        assertThat(result.getTimestamp()).isNotNull();
    }

    @Test
    void getRevenueReturnsZeroWhenNoCharges() {
        Setor setor = new Setor();
        setor.setName("A");

        when(sectorRepository.encontrarPorNome("A")).thenReturn(Optional.of(setor));
        when(vehicleRepository.somarReceitaPorSetorData("A", LocalDate.of(2025, 1, 1)))
                .thenReturn(BigDecimal.ZERO);

        DtoReceita result = revenueService.obterReceita(LocalDate.of(2025, 1, 1), "A");

        assertThat(result.getAmount()).isEqualByComparingTo("0.00");
    }

    @Test
    void getRevenueThrowsWhenSectorNotFound() {
        when(sectorRepository.encontrarPorNome("X")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> revenueService.obterReceita(LocalDate.of(2025, 1, 1), "X"))
                .isInstanceOf(ExcecaoRecursoNaoEncontrado.class)
                .hasMessageContaining("Unknown setor");
    }
}
