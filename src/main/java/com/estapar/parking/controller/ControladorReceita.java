package com.estapar.parking.controller;

import com.estapar.parking.dto.DtoReceita;
import com.estapar.parking.service.ServicoReceita;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/revenue")
@RequiredArgsConstructor
public class ControladorReceita {

    private final ServicoReceita revenueService;

    @GetMapping
    public ResponseEntity<DtoReceita> obterReceita(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam String setor) {
        return ResponseEntity.ok(revenueService.obterReceita(date, setor));
    }
}
