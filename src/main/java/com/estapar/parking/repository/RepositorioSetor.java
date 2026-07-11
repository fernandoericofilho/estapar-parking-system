package com.estapar.parking.repository;

import com.estapar.parking.domain.Setor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RepositorioSetor extends JpaRepository<Setor, Long> {
    Optional<Setor> encontrarPorNome(String name);
}
