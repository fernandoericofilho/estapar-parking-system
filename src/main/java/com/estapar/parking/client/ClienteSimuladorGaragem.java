package com.estapar.parking.client;

import com.estapar.parking.dto.RespostaConfiguracaoGaragem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ClienteSimuladorGaragem {

    private final RestClient restClient;

    public ClienteSimuladorGaragem(@Value("${garage.simulator-url}") String simulatorUrl) {
        this.restClient = RestClient.builder().baseUrl(simulatorUrl).build();
    }

    public RespostaConfiguracaoGaragem buscarConfiguracaoGaragem() {
        return restClient.get()
                .uri("/garage")
                .retrieve()
                .body(RespostaConfiguracaoGaragem.class);
    }
}
