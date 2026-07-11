package com.estapar.parking.config;

import com.estapar.parking.client.ClienteSimuladorGaragem;
import com.estapar.parking.domain.VagaEstacionamento;
import com.estapar.parking.domain.Setor;
import com.estapar.parking.dto.RespostaConfiguracaoGaragem;
import com.estapar.parking.repository.RepositorioVagaEstacionamento;
import com.estapar.parking.repository.RepositorioSetor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class InicializadorGaragem implements CommandLineRunner {

    private final ClienteSimuladorGaragem garageSimulatorClient;
    private final RepositorioSetor sectorRepository;
    private final RepositorioVagaEstacionamento parkingSpotRepository;

    @Override
    public void run(String... args) {
        RespostaConfiguracaoGaragem config = garageSimulatorClient.buscarConfiguracaoGaragem();
        if (config == null || config.getGarage() == null) {
            log.warn("Simulator returned no garage configuration; skipping initialization");
            return;
        }

        Map<String, Setor> sectorsByName = new HashMap<>();
        for (RespostaConfiguracaoGaragem.SectorConfig sectorConfig : config.getGarage()) {
            Setor setor = sectorRepository.encontrarPorNome(sectorConfig.getSetor())
                    .orElseGet(Setor::new);
            setor.setName(sectorConfig.getSetor());
            setor.setPrecoBase(sectorConfig.getPrecoBase());
            setor.setCapacidadeMaxima(sectorConfig.getCapacidadeMaxima());
            if (setor.getOcupacaoAtual() == null) {
                setor.setOcupacaoAtual(0);
            }
            if (setor.getFechado() == null) {
                setor.setFechado(false);
            }
            setor = sectorRepository.save(setor);
            sectorsByName.put(setor.getName(), setor);
        }

        if (config.getSpots() != null) {
            for (RespostaConfiguracaoGaragem.SpotConfig spotConfig : config.getSpots()) {
                Setor setor = sectorsByName.get(spotConfig.getSetor());
                if (setor == null) {
                    log.warn("Spot {} references unknown setor {}", spotConfig.getId(), spotConfig.getSetor());
                    continue;
                }
                VagaEstacionamento vaga = parkingSpotRepository.findById(spotConfig.getId())
                        .orElseGet(VagaEstacionamento::new);
                vaga.setId(spotConfig.getId());
                vaga.setSetor(setor);
                vaga.setLatitude(spotConfig.getLat());
                vaga.setLongitude(spotConfig.getLng());
                if (vaga.getOcupada() == null) {
                    vaga.setOcupada(false);
                }
                parkingSpotRepository.save(vaga);
            }
        }

        log.info("Garage configuration loaded: {} sectors, {} spots",
                config.getGarage().size(), config.getSpots() == null ? 0 : config.getSpots().size());
    }
}
