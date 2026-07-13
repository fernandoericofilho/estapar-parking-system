package com.estapar.parking.service;

import com.estapar.parking.controller.response.RevenueResponse;
import com.estapar.parking.repository.SectorRepository;
import com.estapar.parking.repository.VehicleRepository;
import com.estapar.parking.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
@RequiredArgsConstructor
public class RevenueService {

    private final VehicleRepository vehicleRepository;
    private final SectorRepository sectorRepository;

    public RevenueResponse getRevenue(LocalDate date, String sector) {
        sectorRepository.findByName(sector)
                .orElseThrow(() -> new ResourceNotFoundException("Unknown sector: " + sector));

        var amount = vehicleRepository.sumRevenueBySectorAndDate(sector, date);
        return new RevenueResponse(amount, "BRL", LocalDateTime.now(ZoneOffset.UTC));
    }
}
