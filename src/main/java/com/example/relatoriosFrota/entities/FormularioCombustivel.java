package com.example.relatoriosFrota.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

import com.example.relatoriosFrota.enuns.Despesa;

@Entity
@Table(name = "tb_combustivel")
@Getter 
@Setter
public class FormularioCombustivel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long idIxcDespesa;

    @ManyToOne
    private Veiculo veiculo;

    @ManyToOne
    private Motorista motorista;

    private Despesa despesa;

    private LocalDate data;

    private Long novoKm;

    private Double valorUnitario;

    private Double valorTotal;

    private Double quantLitro;

    private String observacao;

    private String usuario;

    public FormularioCombustivel() {
    }

    public FormularioCombustivel(Long id, Long idIxcDespesa, Veiculo veiculo, Motorista motorista, Despesa despesa,
        LocalDate data, Long novoKm, Double valorUnitario, Double valorTotal, Double quantLitro, String observacao,
        String usuario) {
      this.id = id;
      this.idIxcDespesa = idIxcDespesa;
      this.veiculo = veiculo;
      this.motorista = motorista;
      this.despesa = despesa;
      this.data = data;
      this.novoKm = novoKm;
      this.valorUnitario = valorUnitario;
      this.valorTotal = valorTotal;
      this.quantLitro = quantLitro;
      this.observacao = observacao;
      this.usuario = usuario;
    }

    
}