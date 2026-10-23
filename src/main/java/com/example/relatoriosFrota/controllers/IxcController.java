package com.example.relatoriosFrota.controllers;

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

    @PostMapping("/salvar/{data}")
    public void salvarDespesasGerais(@PathVariable String data) {
        despesaVeiculoService.SalvarRegistros(data);
    }
}