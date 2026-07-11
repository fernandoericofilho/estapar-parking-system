package com.estapar.parking.service;

import com.estapar.parking.dto.DtoReceita;
import com.estapar.parking.repository.RepositorioSetor;
import com.estapar.parking.repository.RepositorioVeiculo;
import com.estapar.parking.exception.ExcecaoRecursoNaoEncontrado;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
@RequiredArgsConstructor
public class ServicoReceita {

    private final RepositorioVeiculo vehicleRepository;
    private final RepositorioSetor sectorRepository;

    public DtoReceita obterReceita(LocalDate date, String setor) {
        sectorRepository.encontrarPorNome(setor)
                .orElseThrow(() -> new ExcecaoRecursoNaoEncontrado("Unknown setor: " + setor));

        var amount = vehicleRepository.somarReceitaPorSetorData(setor, date);
        return new DtoReceita(amount, "BRL", LocalDateTime.now(ZoneOffset.UTC));
    }
}
