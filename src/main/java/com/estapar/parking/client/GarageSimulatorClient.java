package com.estapar.parking.client;

import com.estapar.parking.dto.GarageConfigResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class GarageSimulatorClient {

    private final RestClient restClient;

    public GarageSimulatorClient(@Value("${garage.simulator-url}") String simulatorUrl) {
        this.restClient = RestClient.builder().baseUrl(simulatorUrl).build();
    }

    public GarageConfigResponse fetchGarageConfig() {
        return restClient.get()
                .uri("/garage")
                .retrieve()
                .body(GarageConfigResponse.class);
    }
}
