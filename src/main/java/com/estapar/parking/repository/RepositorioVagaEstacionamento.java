package com.estapar.parking.repository;

import com.estapar.parking.domain.VagaEstacionamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RepositorioVagaEstacionamento extends JpaRepository<VagaEstacionamento, Long> {
    Optional<VagaEstacionamento> encontrarPorLatitudeLongitude(Double latitude, Double longitude);
}
