package com.example.relatoriosFrota.dto.request;

import java.time.LocalDate;

import com.example.relatoriosFrota.enuns.Despesa;

public record FormularioCombustivelRequest(
        Long idIxcDespesa,
        Long veiculoId,
        Long motoristaId,
        Despesa despesa,
        LocalDate data,
        Long novoKm,
        Double valorUnitario,
        Double valorTotal,
        Double quantLitro,
        String observacao
) {
}