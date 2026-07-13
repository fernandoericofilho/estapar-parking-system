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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ParkingServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private ParkingSpotRepository parkingSpotRepository;
    @Mock
    private SectorRepository sectorRepository;

    private final PricingService pricingService = new PricingService();

    @InjectMocks
    private ParkingService parkingService;

    private Sector sector;
    private ParkingSpot spot;

    @BeforeEach
    void setUp() {
        parkingService = new ParkingService(vehicleRepository, parkingSpotRepository, sectorRepository, pricingService);

        sector = new Sector();
        sector.setId(1L);
        sector.setName("A");
        sector.setBasePrice(new BigDecimal("10.00"));
        sector.setMaxCapacity(4);
        sector.setCurrentOccupancy(0);
        sector.setIsClosed(false);

        spot = new ParkingSpot();
        spot.setId(1L);
        spot.setSector(sector);
        spot.setLatitude(-23.5);
        spot.setLongitude(-46.6);
        spot.setIsOccupied(false);
    }

    @Test
    void entryRejectedWhenGarageFull() {
        sector.setCurrentOccupancy(4);
        when(vehicleRepository.findByLicensePlateAndExitTimeIsNull("ZUL0001")).thenReturn(Optional.empty());
        when(sectorRepository.findAll()).thenReturn(List.of(sector));

        WebhookEventDto event = new WebhookEventDto();
        event.setLicensePlate("ZUL0001");
        event.setEventType("ENTRY");
        event.setEntryTime(OffsetDateTime.now());

        assertThatThrownBy(() -> parkingService.handleEntry(event))
                .isInstanceOf(GarageFullException.class);

        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void entryRejectedWhenVehicleAlreadyInside() {
        when(vehicleRepository.findByLicensePlateAndExitTimeIsNull("ZUL0001"))
                .thenReturn(Optional.of(new Vehicle()));

        WebhookEventDto event = new WebhookEventDto();
        event.setLicensePlate("ZUL0001");
        event.setEventType("ENTRY");
        event.setEntryTime(OffsetDateTime.now());

        assertThatThrownBy(() -> parkingService.handleEntry(event))
                .isInstanceOf(InvalidEventException.class);
    }

    @Test
    void entrySucceedsAndSavesVehicle() {
        when(vehicleRepository.findByLicensePlateAndExitTimeIsNull("ZUL0001")).thenReturn(Optional.empty());
        when(sectorRepository.findAll()).thenReturn(List.of(sector));

        WebhookEventDto event = new WebhookEventDto();
        event.setLicensePlate("ZUL0001");
        event.setEventType("ENTRY");
        event.setEntryTime(OffsetDateTime.parse("2025-01-01T12:00:00.000Z"));

        parkingService.handleEntry(event);

        verify(vehicleRepository).save(argThat(v ->
                v.getLicensePlate().equals("ZUL0001") && v.getEntryTime() != null));
    }

    @Test
    void entryThrowsWhenMissingEntryTime() {
        WebhookEventDto event = new WebhookEventDto();
        event.setLicensePlate("ZUL0001");
        event.setEventType("ENTRY");
        event.setEntryTime(null);

        assertThatThrownBy(() -> parkingService.handleEntry(event))
                .isInstanceOf(InvalidEventException.class)
                .hasMessageContaining("entryTime");
    }

    @Test
    void parkedThrowsWhenMissingCoordinates() {
        WebhookEventDto event = new WebhookEventDto();
        event.setLicensePlate("ZUL0001");
        event.setEventType("PARKED");
        event.setLat(null);
        event.setLng(-46.6);

        assertThatThrownBy(() -> parkingService.handleParked(event))
                .isInstanceOf(InvalidEventException.class)
                .hasMessageContaining("lat/lng");
    }

    @Test
    void exitThrowsWhenMissingExitTime() {
        WebhookEventDto event = new WebhookEventDto();
        event.setLicensePlate("ZUL0001");
        event.setEventType("EXIT");
        event.setExitTime(null);

        assertThatThrownBy(() -> parkingService.handleExit(event))
                .isInstanceOf(InvalidEventException.class)
                .hasMessageContaining("exitTime");
    }

    @Test
    void parkedAssignsSpotAndClosesSectorAtFullCapacity() {
        sector.setCurrentOccupancy(3);
        Vehicle vehicle = new Vehicle();
        vehicle.setLicensePlate("ZUL0001");

        when(vehicleRepository.findByLicensePlateAndExitTimeIsNull("ZUL0001")).thenReturn(Optional.of(vehicle));
        when(parkingSpotRepository.findByLatitudeAndLongitude(-23.5, -46.6)).thenReturn(Optional.of(spot));

        WebhookEventDto event = new WebhookEventDto();
        event.setLicensePlate("ZUL0001");
        event.setEventType("PARKED");
        event.setLat(-23.5);
        event.setLng(-46.6);

        parkingService.handleParked(event);

        assertThat(spot.getIsOccupied()).isTrue();
        assertThat(sector.getCurrentOccupancy()).isEqualTo(4);
        assertThat(sector.getIsClosed()).isTrue();
        assertThat(vehicle.getSpot()).isEqualTo(spot);
        assertThat(vehicle.getAppliedPrice()).isNotNull();
    }

    @Test
    void parkedRejectedWhenSectorClosed() {
        sector.setIsClosed(true);
        Vehicle vehicle = new Vehicle();
        vehicle.setLicensePlate("ZUL0001");

        when(vehicleRepository.findByLicensePlateAndExitTimeIsNull("ZUL0001")).thenReturn(Optional.of(vehicle));
        when(parkingSpotRepository.findByLatitudeAndLongitude(-23.5, -46.6)).thenReturn(Optional.of(spot));

        WebhookEventDto event = new WebhookEventDto();
        event.setLicensePlate("ZUL0001");
        event.setEventType("PARKED");
        event.setLat(-23.5);
        event.setLng(-46.6);

        assertThatThrownBy(() -> parkingService.handleParked(event))
                .isInstanceOf(GarageFullException.class);
    }

    @Test
    void parkedThrowsWhenNoOpenEntry() {
        when(vehicleRepository.findByLicensePlateAndExitTimeIsNull("ZUL0001")).thenReturn(Optional.empty());

        WebhookEventDto event = new WebhookEventDto();
        event.setLicensePlate("ZUL0001");
        event.setEventType("PARKED");
        event.setLat(-23.5);
        event.setLng(-46.6);

        assertThatThrownBy(() -> parkingService.handleParked(event))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void exitCalculatesChargeAndFreesSpot() {
        spot.setIsOccupied(true);
        sector.setCurrentOccupancy(1);

        Vehicle vehicle = new Vehicle();
        vehicle.setLicensePlate("ZUL0001");
        vehicle.setSpot(spot);
        vehicle.setEntryTime(java.time.LocalDateTime.of(2025, 1, 1, 12, 0));
        vehicle.setAppliedPrice(new BigDecimal("10.00"));

        when(vehicleRepository.findByLicensePlateAndExitTimeIsNull("ZUL0001")).thenReturn(Optional.of(vehicle));
        when(parkingSpotRepository.save(any())).thenReturn(spot);
        when(sectorRepository.save(any())).thenReturn(sector);

        WebhookEventDto event = new WebhookEventDto();
        event.setLicensePlate("ZUL0001");
        event.setEventType("EXIT");
        event.setExitTime(OffsetDateTime.parse("2025-01-01T13:05:00.000Z"));

        parkingService.handleExit(event);

        assertThat(vehicle.getChargeAmount()).isEqualByComparingTo("10.00");
        assertThat(spot.getIsOccupied()).isFalse();
        assertThat(sector.getCurrentOccupancy()).isZero();
        assertThat(sector.getIsClosed()).isFalse();
    }

    @Test
    void exitThrowsWhenVehicleNeverParked() {
        Vehicle vehicle = new Vehicle();
        vehicle.setLicensePlate("ZUL0001");

        when(vehicleRepository.findByLicensePlateAndExitTimeIsNull("ZUL0001")).thenReturn(Optional.of(vehicle));

        WebhookEventDto event = new WebhookEventDto();
        event.setLicensePlate("ZUL0001");
        event.setEventType("EXIT");
        event.setExitTime(OffsetDateTime.now());

        assertThatThrownBy(() -> parkingService.handleExit(event))
                .isInstanceOf(InvalidEventException.class);
    }
}
