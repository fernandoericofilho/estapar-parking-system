package com.estapar.parking.service;

import com.estapar.parking.controller.response.RevenueResponse;
import com.estapar.parking.exception.ResourceNotFoundException;
import com.estapar.parking.repository.SectorRepository;
import com.estapar.parking.repository.VehicleRepository;
import com.estapar.parking.domain.Sector;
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
class RevenueServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private SectorRepository sectorRepository;

    @InjectMocks
    private RevenueService revenueService;

    @Test
    void getRevenueReturnsSumForValidSectorAndDate() {
        Sector sector = new Sector();
        sector.setName("A");

        when(sectorRepository.findByName("A")).thenReturn(Optional.of(sector));
        when(vehicleRepository.sumRevenueBySectorAndDate("A", LocalDate.of(2025, 1, 1)))
                .thenReturn(new BigDecimal("150.50"));

        RevenueResponse result = revenueService.getRevenue(LocalDate.of(2025, 1, 1), "A");

        assertThat(result.getAmount()).isEqualByComparingTo("150.50");
        assertThat(result.getCurrency()).isEqualTo("BRL");
        assertThat(result.getTimestamp()).isNotNull();
    }

    @Test
    void getRevenueReturnsZeroWhenNoCharges() {
        Sector sector = new Sector();
        sector.setName("A");

        when(sectorRepository.findByName("A")).thenReturn(Optional.of(sector));
        when(vehicleRepository.sumRevenueBySectorAndDate("A", LocalDate.of(2025, 1, 1)))
                .thenReturn(BigDecimal.ZERO);

        RevenueResponse result = revenueService.getRevenue(LocalDate.of(2025, 1, 1), "A");

        assertThat(result.getAmount()).isEqualByComparingTo("0.00");
    }

    @Test
    void getRevenueThrowsWhenSectorNotFound() {
        when(sectorRepository.findByName("X")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> revenueService.getRevenue(LocalDate.of(2025, 1, 1), "X"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Unknown sector");
    }
}
