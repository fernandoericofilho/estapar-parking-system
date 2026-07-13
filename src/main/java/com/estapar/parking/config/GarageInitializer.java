package com.estapar.parking.config;

import com.estapar.parking.client.GarageSimulatorClient;
import com.estapar.parking.domain.ParkingSpot;
import com.estapar.parking.domain.Sector;
import com.estapar.parking.dto.GarageConfigResponse;
import com.estapar.parking.repository.ParkingSpotRepository;
import com.estapar.parking.repository.SectorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class GarageInitializer implements CommandLineRunner {

    private final GarageSimulatorClient garageSimulatorClient;
    private final SectorRepository sectorRepository;
    private final ParkingSpotRepository parkingSpotRepository;

    @Override
    public void run(String... args) {
        GarageConfigResponse config = garageSimulatorClient.fetchGarageConfig();
        if (config == null || config.getGarage() == null) {
            log.warn("Simulator returned no garage configuration; skipping initialization");
            return;
        }

        Map<String, Sector> sectorsByName = new HashMap<>();
        for (GarageConfigResponse.SectorConfig sectorConfig : config.getGarage()) {
            Sector sector = sectorRepository.findByName(sectorConfig.getSector())
                    .orElseGet(Sector::new);
            sector.setName(sectorConfig.getSector());
            sector.setBasePrice(sectorConfig.getBasePrice());
            sector.setMaxCapacity(sectorConfig.getMaxCapacity());
            if (sector.getCurrentOccupancy() == null) {
                sector.setCurrentOccupancy(0);
            }
            if (sector.getIsClosed() == null) {
                sector.setIsClosed(false);
            }
            sector = sectorRepository.save(sector);
            sectorsByName.put(sector.getName(), sector);
        }

        if (config.getSpots() != null) {
            for (GarageConfigResponse.SpotConfig spotConfig : config.getSpots()) {
                Sector sector = sectorsByName.get(spotConfig.getSector());
                if (sector == null) {
                    log.warn("Spot {} references unknown sector {}", spotConfig.getId(), spotConfig.getSector());
                    continue;
                }
                ParkingSpot spot = parkingSpotRepository.findById(spotConfig.getId())
                        .orElseGet(ParkingSpot::new);
                spot.setId(spotConfig.getId());
                spot.setSector(sector);
                spot.setLatitude(spotConfig.getLat());
                spot.setLongitude(spotConfig.getLng());
                if (spot.getIsOccupied() == null) {
                    spot.setIsOccupied(false);
                }
                parkingSpotRepository.save(spot);
            }
        }

        log.info("Garage configuration loaded: {} sectors, {} spots",
                config.getGarage().size(), config.getSpots() == null ? 0 : config.getSpots().size());
    }
}
