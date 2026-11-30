package com.example.relatoriosFrota.controllers;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.relatoriosFrota.services.DespesaVeiculoService;

@RestController
@RequestMapping("/despesas-ixc")
public class IxcController {

    private final DespesaVeiculoService despesaVeiculoService;

    public IxcController(DespesaVeiculoService despesaVeiculoService) {
        this.despesaVeiculoService = despesaVeiculoService;
    }

    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd-MM-yyyy");

    @PostMapping("/salvar/{data}")
    public ResponseEntity<String> salvarDia(
            @PathVariable String data) {

        despesaVeiculoService.SalvarRegistros(data);

        return ResponseEntity.ok(
                "Importação do dia " + data + " concluída.");
    }

    @PostMapping("/salvar-mes/{mes}/{ano}")
    public ResponseEntity<String> salvarMes(
            @PathVariable int mes,
            @PathVariable int ano) {

        if (mes < 1 || mes > 12) {
            return ResponseEntity.badRequest()
                    .body("Mês inválido. Informe um valor entre 1 e 12.");
        }

        if (ano < 2000 || ano > 2100) {
            return ResponseEntity.badRequest()
                    .body("Ano inválido.");
        }

        YearMonth periodo = YearMonth.of(ano, mes);

        int diasProcessados = 0;
        int diasComErro = 0;

        for (int dia = 1; dia <= periodo.lengthOfMonth(); dia++) {
            LocalDate data = periodo.atDay(dia);
            String dataFormatada = data.format(FORMATO_DATA);

            try {
                despesaVeiculoService.SalvarRegistros(dataFormatada);
                diasProcessados++;
            } catch (Exception e) {
                diasComErro++;
            }
        }

        String resultado = String.format(
                "Importação de %02d/%d concluída. "
                + "Dias processados: %d. Dias com erro: %d.",
                mes,
                ano,
                diasProcessados,
                diasComErro
        );

        if (diasComErro > 0) {
            return ResponseEntity.internalServerError()
                    .body(resultado);
        }

        return ResponseEntity.ok(resultado);
    }
}
