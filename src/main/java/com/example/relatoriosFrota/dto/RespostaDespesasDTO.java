package com.example.relatoriosFrota.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties (ignoreUnknown = true)
public record RespostaDespesasDTO(
        String page,
        String total,
        List<DespesaVeiculoDTO> registros
) {}