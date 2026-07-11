package com.estapar.parking.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Entity
@Table(name = "sectors")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Setor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(nullable = false)
    private Integer capacidadeMaxima;

    @Column(nullable = false)
    private BigDecimal precoBase;

    @Column(nullable = false)
    private Integer ocupacaoAtual = 0;

    @Column(nullable = false)
    private Boolean fechado = false;

    public Integer obterVagasDisponiveis() {
        return capacidadeMaxima - ocupacaoAtual;
    }

    public Double obterPercentualOcupacao() {
        return (double) (ocupacaoAtual * 100) / capacidadeMaxima;
    }
}
