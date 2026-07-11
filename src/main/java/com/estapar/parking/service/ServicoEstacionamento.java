package com.estapar.parking.service;

import com.estapar.parking.domain.VagaEstacionamento;
import com.estapar.parking.domain.Setor;
import com.estapar.parking.domain.Veiculo;
import com.estapar.parking.dto.DtoEventoWebhook;
import com.estapar.parking.exception.ExcecaoGaragemCheio;
import com.estapar.parking.exception.ExcecaoEventoInvalido;
import com.estapar.parking.exception.ExcecaoRecursoNaoEncontrado;
import com.estapar.parking.repository.RepositorioVagaEstacionamento;
import com.estapar.parking.repository.RepositorioSetor;
import com.estapar.parking.repository.RepositorioVeiculo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ServicoEstacionamento {

    private final RepositorioVeiculo vehicleRepository;
    private final RepositorioVagaEstacionamento parkingSpotRepository;
    private final RepositorioSetor sectorRepository;
    private final ServicoPrecificacao pricingService;

    @Transactional
    public void processarEntrada(DtoEventoWebhook event) {
        if (event.getHorarioEntrada() == null) {
            throw new ExcecaoEventoInvalido("ENTRY event missing required horarioEntrada field");
        }

        vehicleRepository.encontrarPorPlacaSaidaNula(event.getPlaca())
                .ifPresent(v -> {
                    throw new ExcecaoEventoInvalido("Veiculo already inside the garage: " + event.getPlaca());
                });

        List<Setor> sectors = sectorRepository.findAll();
        boolean garageFull = !sectors.isEmpty() && sectors.stream()
                .allMatch(s -> s.getOcupacaoAtual() >= s.getCapacidadeMaxima());
        if (garageFull) {
            throw new ExcecaoGaragemCheio("Garage is at full capacity, entry denied for " + event.getPlaca());
        }

        Veiculo veiculo = new Veiculo();
        veiculo.setPlaca(event.getPlaca());
        veiculo.setHorarioEntrada(event.getHorarioEntrada().toLocalDateTime());
        veiculo.setPercentualOcupacaoEntrada(0.0);
        vehicleRepository.save(veiculo);
        log.info("Veiculo {} entered the garage at {}", veiculo.getPlaca(), veiculo.getHorarioEntrada());
    }

    @Transactional
    public void processarEstacionado(DtoEventoWebhook event) {
        if (event.getLat() == null || event.getLng() == null) {
            throw new ExcecaoEventoInvalido("PARKED event missing required lat/lng coordinates");
        }

        Veiculo veiculo = vehicleRepository.encontrarPorPlacaSaidaNula(event.getPlaca())
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "No open entry found for veiculo " + event.getPlaca()));

        VagaEstacionamento vaga = parkingSpotRepository.encontrarPorLatitudeLongitude(event.getLat(), event.getLng())
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "No parking vaga found at coordinates (" + event.getLat() + ", " + event.getLng() + ")"));

        if (Boolean.TRUE.equals(vaga.getOcupada())) {
            throw new ExcecaoEventoInvalido("Parking vaga " + vaga.getId() + " is already occupied");
        }

        Setor setor = vaga.getSetor();
        if (Boolean.TRUE.equals(setor.getFechado())) {
            throw new ExcecaoGaragemCheio("Setor " + setor.getName() + " is closed (full capacity)");
        }

        double occupancyPercentage = setor.obterPercentualOcupacao();
        BigDecimal precoAplicado = pricingService.precoAplicado(setor.getPrecoBase(), occupancyPercentage);

        vaga.setOcupada(true);
        parkingSpotRepository.save(vaga);

        setor.setOcupacaoAtual(setor.getOcupacaoAtual() + 1);
        if (setor.getOcupacaoAtual() >= setor.getCapacidadeMaxima()) {
            setor.setFechado(true);
        }
        sectorRepository.save(setor);

        veiculo.setVaga(vaga);
        veiculo.setPercentualOcupacaoEntrada(occupancyPercentage);
        veiculo.setPrecoAplicado(precoAplicado);
        vehicleRepository.save(veiculo);
        log.info("Veiculo {} parked at vaga {} (setor {}, applied price {})",
                veiculo.getPlaca(), vaga.getId(), setor.getName(), precoAplicado);
    }

    @Transactional
    public void processarSaida(DtoEventoWebhook event) {
        if (event.getHorarioSaida() == null) {
            throw new ExcecaoEventoInvalido("EXIT event missing required horarioSaida field");
        }

        Veiculo veiculo = vehicleRepository.encontrarPorPlacaSaidaNula(event.getPlaca())
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado(
                        "No open entry found for veiculo " + event.getPlaca()));

        VagaEstacionamento vaga = veiculo.getVaga();
        if (vaga == null) {
            throw new ExcecaoEventoInvalido("Veiculo " + event.getPlaca() + " was never parked");
        }

        LocalDateTime horarioSaida = event.getHorarioSaida().toLocalDateTime();
        Duration duration = Duration.between(veiculo.getHorarioEntrada(), horarioSaida);
        BigDecimal charge = pricingService.calcularCobranca(veiculo.getPrecoAplicado(), duration);

        veiculo.setHorarioSaida(horarioSaida);
        veiculo.setValorCobranca(charge);
        vehicleRepository.save(veiculo);

        vaga.setOcupada(false);
        parkingSpotRepository.save(vaga);

        Setor setor = vaga.getSetor();
        setor.setOcupacaoAtual(Math.max(0, setor.getOcupacaoAtual() - 1));
        setor.setFechado(false);
        sectorRepository.save(setor);

        log.info("Veiculo {} exited, charged {} for duration {}", veiculo.getPlaca(), charge, duration);
    }
}
