package com.estapar.parking.controller;

import com.estapar.parking.dto.WebhookEventDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/webhook")
public class WebhookController {

    @PostMapping
    public ResponseEntity<Void> handleEvent(@RequestBody WebhookEventDto event) {
        // TODO: Implement webhook event handling
        return ResponseEntity.ok().build();
    }
}
