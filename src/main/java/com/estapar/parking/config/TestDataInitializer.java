package com.estapar.parking.config;

import com.estapar.parking.domain.ParkingSpot;
import com.estapar.parking.domain.Sector;
import com.estapar.parking.repository.ParkingSpotRepository;
import com.estapar.parking.repository.SectorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
@Slf4j
@Profile("h2")
public class TestDataInitializer implements CommandLineRunner {

    private final SectorRepository sectorRepository;
    private final ParkingSpotRepository parkingSpotRepository;

    @Override
    public void run(String... args) {
        // Only initialize if no sectors exist
        if (!sectorRepository.findAll().isEmpty()) {
            log.info("Sectors already exist, skipping test data initialization");
            return;
        }

        log.info("Initializing test data for H2 profile");

        // Create Sector A: 10 spots, base price 10.00
        Sector sectorA = new Sector();
        sectorA.setName("A");
        sectorA.setBasePrice(new BigDecimal("10.00"));
        sectorA.setMaxCapacity(10);
        sectorA.setCurrentOccupancy(0);
        sectorA.setIsClosed(false);
        sectorA = sectorRepository.save(sectorA);

        // Create Sector B: 5 spots, base price 15.00
        Sector sectorB = new Sector();
        sectorB.setName("B");
        sectorB.setBasePrice(new BigDecimal("15.00"));
        sectorB.setMaxCapacity(5);
        sectorB.setCurrentOccupancy(0);
        sectorB.setIsClosed(false);
        sectorB = sectorRepository.save(sectorB);

        // Create parking spots for Sector A
        for (int i = 1; i <= 10; i++) {
            ParkingSpot spot = new ParkingSpot();
            spot.setId((long) i);
            spot.setSector(sectorA);
            spot.setLatitude(-23.561684 + (i * 0.0001));
            spot.setLongitude(-46.655981 + (i * 0.0001));
            spot.setIsOccupied(false);
            parkingSpotRepository.save(spot);
        }

        // Create parking spots for Sector B
        for (int i = 1; i <= 5; i++) {
            ParkingSpot spot = new ParkingSpot();
            spot.setId((long) (10 + i));
            spot.setSector(sectorB);
            spot.setLatitude(-23.562684 + (i * 0.0001));
            spot.setLongitude(-46.656981 + (i * 0.0001));
            spot.setIsOccupied(false);
            parkingSpotRepository.save(spot);
        }

        log.info("Test data initialization complete: 2 sectors, 15 parking spots");
    }
}
