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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServicoEstacionamentoTest {

    @Mock
    private RepositorioVeiculo vehicleRepository;
    @Mock
    private RepositorioVagaEstacionamento parkingSpotRepository;
    @Mock
    private RepositorioSetor sectorRepository;

    private final ServicoPrecificacao pricingService = new ServicoPrecificacao();

    @InjectMocks
    private ServicoEstacionamento parkingService;

    private Setor setor;
    private VagaEstacionamento vaga;

    @BeforeEach
    void setUp() {
        parkingService = new ServicoEstacionamento(vehicleRepository, parkingSpotRepository, sectorRepository, pricingService);

        setor = new Setor();
        setor.setId(1L);
        setor.setName("A");
        setor.setPrecoBase(new BigDecimal("10.00"));
        setor.setCapacidadeMaxima(4);
        setor.setOcupacaoAtual(0);
        setor.setFechado(false);

        vaga = new VagaEstacionamento();
        vaga.setId(1L);
        vaga.setSetor(setor);
        vaga.setLatitude(-23.5);
        vaga.setLongitude(-46.6);
        vaga.setOcupada(false);
    }

    @Test
    void entryRejectedWhenGarageFull() {
        setor.setOcupacaoAtual(4);
        when(vehicleRepository.encontrarPorPlacaSaidaNula("ZUL0001")).thenReturn(Optional.empty());
        when(sectorRepository.findAll()).thenReturn(List.of(setor));

        DtoEventoWebhook event = new DtoEventoWebhook();
        event.setPlaca("ZUL0001");
        event.setTipoEvento("ENTRY");
        event.setHorarioEntrada(OffsetDateTime.now());

        assertThatThrownBy(() -> parkingService.processarEntrada(event))
                .isInstanceOf(ExcecaoGaragemCheio.class);

        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void entryRejectedWhenVehicleAlreadyInside() {
        when(vehicleRepository.encontrarPorPlacaSaidaNula("ZUL0001"))
                .thenReturn(Optional.of(new Veiculo()));

        DtoEventoWebhook event = new DtoEventoWebhook();
        event.setPlaca("ZUL0001");
        event.setTipoEvento("ENTRY");
        event.setHorarioEntrada(OffsetDateTime.now());

        assertThatThrownBy(() -> parkingService.processarEntrada(event))
                .isInstanceOf(ExcecaoEventoInvalido.class);
    }

    @Test
    void entrySucceedsAndSavesVehicle() {
        when(vehicleRepository.encontrarPorPlacaSaidaNula("ZUL0001")).thenReturn(Optional.empty());
        when(sectorRepository.findAll()).thenReturn(List.of(setor));

        DtoEventoWebhook event = new DtoEventoWebhook();
        event.setPlaca("ZUL0001");
        event.setTipoEvento("ENTRY");
        event.setHorarioEntrada(OffsetDateTime.parse("2025-01-01T12:00:00.000Z"));

        parkingService.processarEntrada(event);

        verify(vehicleRepository).save(argThat(v ->
                v.getPlaca().equals("ZUL0001") && v.getHorarioEntrada() != null));
    }

    @Test
    void entryThrowsWhenMissingEntryTime() {
        DtoEventoWebhook event = new DtoEventoWebhook();
        event.setPlaca("ZUL0001");
        event.setTipoEvento("ENTRY");
        event.setHorarioEntrada(null);

        assertThatThrownBy(() -> parkingService.processarEntrada(event))
                .isInstanceOf(ExcecaoEventoInvalido.class)
                .hasMessageContaining("horarioEntrada");
    }

    @Test
    void parkedThrowsWhenMissingCoordinates() {
        DtoEventoWebhook event = new DtoEventoWebhook();
        event.setPlaca("ZUL0001");
        event.setTipoEvento("PARKED");
        event.setLat(null);
        event.setLng(-46.6);

        assertThatThrownBy(() -> parkingService.processarEstacionado(event))
                .isInstanceOf(ExcecaoEventoInvalido.class)
                .hasMessageContaining("lat/lng");
    }

    @Test
    void exitThrowsWhenMissingExitTime() {
        DtoEventoWebhook event = new DtoEventoWebhook();
        event.setPlaca("ZUL0001");
        event.setTipoEvento("EXIT");
        event.setHorarioSaida(null);

        assertThatThrownBy(() -> parkingService.processarSaida(event))
                .isInstanceOf(ExcecaoEventoInvalido.class)
                .hasMessageContaining("horarioSaida");
    }

    @Test
    void parkedAssignsSpotAndClosesSectorAtFullCapacity() {
        setor.setOcupacaoAtual(3);
        Veiculo veiculo = new Veiculo();
        veiculo.setPlaca("ZUL0001");

        when(vehicleRepository.encontrarPorPlacaSaidaNula("ZUL0001")).thenReturn(Optional.of(veiculo));
        when(parkingSpotRepository.encontrarPorLatitudeLongitude(-23.5, -46.6)).thenReturn(Optional.of(vaga));

        DtoEventoWebhook event = new DtoEventoWebhook();
        event.setPlaca("ZUL0001");
        event.setTipoEvento("PARKED");
        event.setLat(-23.5);
        event.setLng(-46.6);

        parkingService.processarEstacionado(event);

        assertThat(vaga.getOcupada()).isTrue();
        assertThat(setor.getOcupacaoAtual()).isEqualTo(4);
        assertThat(setor.getFechado()).isTrue();
        assertThat(veiculo.getVaga()).isEqualTo(vaga);
        assertThat(veiculo.getPrecoAplicado()).isNotNull();
    }

    @Test
    void parkedRejectedWhenSectorClosed() {
        setor.setFechado(true);
        Veiculo veiculo = new Veiculo();
        veiculo.setPlaca("ZUL0001");

        when(vehicleRepository.encontrarPorPlacaSaidaNula("ZUL0001")).thenReturn(Optional.of(veiculo));
        when(parkingSpotRepository.encontrarPorLatitudeLongitude(-23.5, -46.6)).thenReturn(Optional.of(vaga));

        DtoEventoWebhook event = new DtoEventoWebhook();
        event.setPlaca("ZUL0001");
        event.setTipoEvento("PARKED");
        event.setLat(-23.5);
        event.setLng(-46.6);

        assertThatThrownBy(() -> parkingService.processarEstacionado(event))
                .isInstanceOf(ExcecaoGaragemCheio.class);
    }

    @Test
    void parkedThrowsWhenNoOpenEntry() {
        when(vehicleRepository.encontrarPorPlacaSaidaNula("ZUL0001")).thenReturn(Optional.empty());

        DtoEventoWebhook event = new DtoEventoWebhook();
        event.setPlaca("ZUL0001");
        event.setTipoEvento("PARKED");
        event.setLat(-23.5);
        event.setLng(-46.6);

        assertThatThrownBy(() -> parkingService.processarEstacionado(event))
                .isInstanceOf(ExcecaoRecursoNaoEncontrado.class);
    }

    @Test
    void exitCalculatesChargeAndFreesSpot() {
        vaga.setOcupada(true);
        setor.setOcupacaoAtual(1);

        Veiculo veiculo = new Veiculo();
        veiculo.setPlaca("ZUL0001");
        veiculo.setVaga(vaga);
        veiculo.setHorarioEntrada(java.time.LocalDateTime.of(2025, 1, 1, 12, 0));
        veiculo.setPrecoAplicado(new BigDecimal("10.00"));

        when(vehicleRepository.encontrarPorPlacaSaidaNula("ZUL0001")).thenReturn(Optional.of(veiculo));
        when(parkingSpotRepository.save(any())).thenReturn(vaga);
        when(sectorRepository.save(any())).thenReturn(setor);

        DtoEventoWebhook event = new DtoEventoWebhook();
        event.setPlaca("ZUL0001");
        event.setTipoEvento("EXIT");
        event.setHorarioSaida(OffsetDateTime.parse("2025-01-01T13:05:00.000Z"));

        parkingService.processarSaida(event);

        assertThat(veiculo.getValorCobranca()).isEqualByComparingTo("10.00");
        assertThat(vaga.getOcupada()).isFalse();
        assertThat(setor.getOcupacaoAtual()).isZero();
        assertThat(setor.getFechado()).isFalse();
    }

    @Test
    void exitThrowsWhenVehicleNeverParked() {
        Veiculo veiculo = new Veiculo();
        veiculo.setPlaca("ZUL0001");

        when(vehicleRepository.encontrarPorPlacaSaidaNula("ZUL0001")).thenReturn(Optional.of(veiculo));

        DtoEventoWebhook event = new DtoEventoWebhook();
        event.setPlaca("ZUL0001");
        event.setTipoEvento("EXIT");
        event.setHorarioSaida(OffsetDateTime.now());

        assertThatThrownBy(() -> parkingService.processarSaida(event))
                .isInstanceOf(ExcecaoEventoInvalido.class);
    }
}
