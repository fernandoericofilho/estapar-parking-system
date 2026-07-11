package com.estapar.parking.controller;

import com.estapar.parking.dto.DtoEventoWebhook;
import com.estapar.parking.exception.ExcecaoEventoInvalido;
import com.estapar.parking.service.ServicoEstacionamento;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/webhook")
@RequiredArgsConstructor
public class ControladorWebhook {

    private final ServicoEstacionamento parkingService;

    @PostMapping
    public ResponseEntity<Void> handleEvent(@RequestBody DtoEventoWebhook event) {
        if (event.getTipoEvento() == null) {
            throw new ExcecaoEventoInvalido("event_type is required");
        }

        switch (event.getTipoEvento()) {
            case "ENTRY" -> parkingService.processarEntrada(event);
            case "PARKED" -> parkingService.processarEstacionado(event);
            case "EXIT" -> parkingService.processarSaida(event);
            default -> throw new ExcecaoEventoInvalido("Unknown event_type: " + event.getTipoEvento());
        }

        return ResponseEntity.ok().build();
    }
}
