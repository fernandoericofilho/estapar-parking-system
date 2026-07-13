package com.estapar.parking.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

@Data
public class GarageConfigResponse {
    private List<SectorConfig> garage;
    private List<SpotConfig> spots;

    @Data
    public static class SectorConfig {
        private String sector;
        private java.math.BigDecimal basePrice;
        @JsonProperty("max_capacity")
        private Integer maxCapacity;
    }

    @Data
    public static class SpotConfig {
        private Long id;
        private String sector;
        private Double lat;
        private Double lng;
    }
}
