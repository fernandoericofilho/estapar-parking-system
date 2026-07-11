package com.estapar.parking.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

@Data
public class RespostaConfiguracaoGaragem {
    private List<SectorConfig> garage;
    private List<SpotConfig> spots;

    @Data
    public static class SectorConfig {
        private String setor;
        private java.math.BigDecimal precoBase;
        @JsonProperty("max_capacity")
        private Integer capacidadeMaxima;
    }

    @Data
    public static class SpotConfig {
        private Long id;
        private String setor;
        private Double lat;
        private Double lng;
    }
}
