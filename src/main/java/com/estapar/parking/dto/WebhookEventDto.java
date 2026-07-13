package com.estapar.parking.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.time.OffsetDateTime;

@Data
public class WebhookEventDto {
    @JsonProperty("license_plate")
    private String licensePlate;

    @JsonProperty("event_type")
    private String eventType;

    @JsonProperty("entry_time")
    private OffsetDateTime entryTime;

    @JsonProperty("exit_time")
    private OffsetDateTime exitTime;

    private Double lat;
    private Double lng;
}
