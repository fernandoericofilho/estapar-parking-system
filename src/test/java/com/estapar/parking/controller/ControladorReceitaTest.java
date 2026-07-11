package com.estapar.parking.controller;

import com.estapar.parking.dto.DtoReceita;
import com.estapar.parking.service.ServicoReceita;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ControladorReceita.class)
class ControladorReceitaTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ServicoReceita revenueService;

    @Test
    void returnsRevenueForSectorAndDate() throws Exception {
        when(revenueService.obterReceita(eq(LocalDate.of(2025, 1, 1)), eq("A")))
                .thenReturn(new DtoReceita(new BigDecimal("150.00"), "BRL", LocalDateTime.now()));

        mockMvc.perform(get("/revenue").param("date", "2025-01-01").param("setor", "A"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(150.00))
                .andExpect(jsonPath("$.currency").value("BRL"));
    }
}
