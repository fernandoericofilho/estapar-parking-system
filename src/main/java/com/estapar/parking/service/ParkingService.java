package com.estapar.parking.service;

import com.estapar.parking.domain.ParkingSpot;
import com.estapar.parking.domain.Sector;
import com.estapar.parking.domain.Vehicle;
import com.estapar.parking.dto.WebhookEventDto;
import com.estapar.parking.exception.GarageFullException;
import com.estapar.parking.exception.InvalidEventException;
import com.estapar.parking.exception.ResourceNotFoundException;
import com.estapar.parking.repository.ParkingSpotRepository;
import com.estapar.parking.repository.SectorRepository;
import com.estapar.parking.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ParkingService {

    private final VehicleRepository vehicleRepository;
    private final ParkingSpotRepository parkingSpotRepository;
    private final SectorRepository sectorRepository;
    private final PricingService pricingService;

    /**
     * Evento ENTRY: Registra quando um veículo entra no estacionamento
     * Requisitos:
     * - Validar se veículo já está dentro
     * - Verificar se garagem tem vagas disponíveis
     * - Rejeitar entrada se garagem estiver 100% cheia
     */
    @Transactional
    public void handleEntry(WebhookEventDto event) {
        if (event.getEntryTime() == null) {
            throw new InvalidEventException("ENTRY event missing required entryTime field");
        }

        // Validação: rejeita se veículo já está no estacionamento
        vehicleRepository.findByLicensePlateAndExitTimeIsNull(event.getLicensePlate())
                .ifPresent(v -> {
                    throw new InvalidEventException("Vehicle already inside the garage: " + event.getLicensePlate());
                });

        // Validação: rejeita entrada se garagem está 100% cheia
        List<Sector> sectors = sectorRepository.findAll();
        boolean garageFull = !sectors.isEmpty() && sectors.stream()
                .allMatch(s -> s.getCurrentOccupancy() >= s.getMaxCapacity());
        if (garageFull) {
            throw new GarageFullException("Garage is at full capacity, entry denied for " + event.getLicensePlate());
        }

        // Registra entrada do veículo
        Vehicle vehicle = new Vehicle();
        vehicle.setLicensePlate(event.getLicensePlate());
        vehicle.setEntryTime(event.getEntryTime().toLocalDateTime());
        vehicle.setEntryOccupancyPercentage(0.0);
        vehicleRepository.save(vehicle);
        log.info("Vehicle {} entered the garage at {}", vehicle.getLicensePlate(), vehicle.getEntryTime());
    }

    /**
     * Evento PARKED: Registra quando um veículo é estacionado em uma vaga específica
     * Requisitos:
     * - Marcar vaga como ocupada
     * - Aplicar preço dinâmico baseado na ocupação no momento do estacionamento
     * - Incrementar ocupação do setor
     * - Fechar setor se atingir 100% de ocupação
     */
    @Transactional
    public void handleParked(WebhookEventDto event) {
        if (event.getLat() == null || event.getLng() == null) {
            throw new InvalidEventException("PARKED event missing required lat/lng coordinates");
        }

        // Localiza veículo que entrou
        Vehicle vehicle = vehicleRepository.findByLicensePlateAndExitTimeIsNull(event.getLicensePlate())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No open entry found for vehicle " + event.getLicensePlate()));

        // Localiza vaga pela coordenada GPS
        ParkingSpot spot = parkingSpotRepository.findByLatitudeAndLongitude(event.getLat(), event.getLng())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No parking spot found at coordinates (" + event.getLat() + ", " + event.getLng() + ")"));

        if (Boolean.TRUE.equals(spot.getIsOccupied())) {
            throw new InvalidEventException("Parking spot " + spot.getId() + " is already occupied");
        }

        Sector sector = spot.getSector();
        // Validação: rejeita se setor está fechado (100% cheio)
        if (Boolean.TRUE.equals(sector.getIsClosed())) {
            throw new GarageFullException("Sector " + sector.getName() + " is closed (full capacity)");
        }

        // Calcula preço com multiplicador de ocupação no momento do estacionamento
        double occupancyPercentage = sector.getOccupancyPercentage();
        BigDecimal appliedPrice = pricingService.appliedPrice(sector.getBasePrice(), occupancyPercentage);

        // Marca vaga como ocupada
        spot.setIsOccupied(true);
        parkingSpotRepository.save(spot);

        // Incrementa ocupação do setor e verifica se atingiu 100%
        sector.setCurrentOccupancy(sector.getCurrentOccupancy() + 1);
        if (sector.getCurrentOccupancy() >= sector.getMaxCapacity()) {
            sector.setIsClosed(true); // Fecha setor quando atingir 100%
        }
        sectorRepository.save(sector);

        // Registra preço aplicado para uso no momento da saída
        vehicle.setSpot(spot);
        vehicle.setEntryOccupancyPercentage(occupancyPercentage);
        vehicle.setAppliedPrice(appliedPrice);
        vehicleRepository.save(vehicle);
        log.info("Vehicle {} parked at spot {} (sector {}, applied price {})",
                vehicle.getLicensePlate(), spot.getId(), sector.getName(), appliedPrice);
    }

    /**
     * Evento EXIT: Registra quando um veículo sai do estacionamento
     * Requisitos:
     * - Calcular valor cobrado (30 min grátis + tarifa por hora)
     * - Marcar vaga como disponível
     * - Decrementar ocupação do setor
     * - Reabrir setor se voltar abaixo de 100%
     */
    @Transactional
    public void handleExit(WebhookEventDto event) {
        if (event.getExitTime() == null) {
            throw new InvalidEventException("EXIT event missing required exitTime field");
        }

        // Localiza veículo ainda no estacionamento
        Vehicle vehicle = vehicleRepository.findByLicensePlateAndExitTimeIsNull(event.getLicensePlate())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No open entry found for vehicle " + event.getLicensePlate()));

        ParkingSpot spot = vehicle.getSpot();
        if (spot == null) {
            throw new InvalidEventException("Vehicle " + event.getLicensePlate() + " was never parked");
        }

        // Calcula duração e cobrança (30 min grátis + tarifa por hora arredondada para cima)
        LocalDateTime exitTime = event.getExitTime().toLocalDateTime();
        Duration duration = Duration.between(vehicle.getEntryTime(), exitTime);
        BigDecimal charge = pricingService.calculateCharge(vehicle.getAppliedPrice(), duration);

        // Registra saída e valor cobrado
        vehicle.setExitTime(exitTime);
        vehicle.setChargeAmount(charge);
        vehicleRepository.save(vehicle);

        // Marca vaga como disponível
        spot.setIsOccupied(false);
        parkingSpotRepository.save(spot);

        // Decrementa ocupação e reabre setor se necessário
        Sector sector = spot.getSector();
        sector.setCurrentOccupancy(Math.max(0, sector.getCurrentOccupancy() - 1));
        sector.setIsClosed(false); // Reabre setor quando sai um veículo
        sectorRepository.save(sector);

        log.info("Vehicle {} exited, charged {} for duration {}", vehicle.getLicensePlate(), charge, duration);
    }
}
