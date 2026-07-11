package com.estapar.parking.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "vehicles")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Veiculo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String placa;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "spot_id")
    private VagaEstacionamento vaga;

    @Column(nullable = false)
    private LocalDateTime horarioEntrada;

    private LocalDateTime horarioSaida;

    private BigDecimal valorCobranca;

    @Column(nullable = false)
    private Double percentualOcupacaoEntrada;

    private BigDecimal precoAplicado;
}
