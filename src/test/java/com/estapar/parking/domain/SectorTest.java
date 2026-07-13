package com.estapar.parking.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class SectorTest {

    @Test
    void getAvailableSpots() {
        Sector sector = new Sector();
        sector.setMaxCapacity(100);
        sector.setCurrentOccupancy(30);

        assertThat(sector.getAvailableSpots()).isEqualTo(70);
    }

    @Test
    void getOccupancyPercentage() {
        Sector sector = new Sector();
        sector.setMaxCapacity(100);
        sector.setCurrentOccupancy(25);

        assertThat(sector.getOccupancyPercentage()).isEqualTo(25.0);
    }

    @Test
    void getOccupancyPercentageAtCapacity() {
        Sector sector = new Sector();
        sector.setMaxCapacity(100);
        sector.setCurrentOccupancy(100);

        assertThat(sector.getOccupancyPercentage()).isEqualTo(100.0);
    }

    @Test
    void getOccupancyPercentageEmpty() {
        Sector sector = new Sector();
        sector.setMaxCapacity(100);
        sector.setCurrentOccupancy(0);

        assertThat(sector.getOccupancyPercentage()).isEqualTo(0.0);
    }
}
