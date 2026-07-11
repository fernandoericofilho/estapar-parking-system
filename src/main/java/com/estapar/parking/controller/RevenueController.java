package com.estapar.parking.controller;

import com.estapar.parking.dto.RevenueDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/revenue")
public class RevenueController {

    @GetMapping
    public ResponseEntity<RevenueDto> getRevenue(
            @RequestParam String date,
            @RequestParam String sector) {
        // TODO: Implement revenue calculation
        return ResponseEntity.ok(new RevenueDto(
                BigDecimal.ZERO,
                "BRL",
                LocalDateTime.now()
        ));
    }
}
