package com.estapar.parking.repository;

import com.estapar.parking.domain.Veiculo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

public interface RepositorioVeiculo extends JpaRepository<Veiculo, Long> {

    Optional<Veiculo> encontrarPorPlacaSaidaNula(String placa);

    @org.springframework.data.jpa.repository.Query("""
            select coalesce(sum(v.valorCobranca), 0)
            from Veiculo v
            where v.vaga.setor.name = :setor
            and function('date', v.horarioSaida) = :date
            """)
    BigDecimal somarReceitaPorSetorData(String setor, LocalDate date);
}
