package com.estapar.parking.controller;

import com.estapar.parking.dto.WebhookEventDto;
import com.estapar.parking.exception.InvalidEventException;
import com.estapar.parking.service.ParkingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/webhook")
@RequiredArgsConstructor
public class WebhookController {

    private final ParkingService parkingService;

    @PostMapping
    public ResponseEntity<Void> handleEvent(@RequestBody WebhookEventDto event) {
        if (event.getEventType() == null) {
            throw new InvalidEventException("event_type is required");
        }

        switch (event.getEventType()) {
            case "ENTRY" -> parkingService.handleEntry(event);
            case "PARKED" -> parkingService.handleParked(event);
            case "EXIT" -> parkingService.handleExit(event);
            default -> throw new InvalidEventException("Unknown event_type: " + event.getEventType());
        }

        return ResponseEntity.ok().build();
    }
}
