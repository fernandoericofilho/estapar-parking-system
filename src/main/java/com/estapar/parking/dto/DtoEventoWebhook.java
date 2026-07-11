package com.estapar.parking.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.time.OffsetDateTime;

@Data
public class DtoEventoWebhook {
    @JsonProperty("license_plate")
    private String placa;

    @JsonProperty("event_type")
    private String tipoEvento;

    @JsonProperty("entry_time")
    private OffsetDateTime horarioEntrada;

    @JsonProperty("exit_time")
    private OffsetDateTime horarioSaida;

    private Double lat;
    private Double lng;
}
