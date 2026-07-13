package com.estapar.parking.client;

import com.estapar.parking.dto.GarageConfigDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
@Slf4j
public class GarageSimulatorClient {

    private final RestClient restClient;

    public GarageSimulatorClient(@Value("${garage.simulator-url}") String simulatorUrl) {
        this.restClient = RestClient.builder().baseUrl(simulatorUrl).build();
    }

    public GarageConfigDto fetchGarageConfig() {
        try {
            return restClient.get()
                    .uri("/garage")
                    .retrieve()
                    .body(GarageConfigDto.class);
        } catch (RestClientException e) {
            log.warn("Failed to fetch garage configuration from simulator: {}", e.getMessage());
            return null;
        }
    }
}
