
package com.example.relatoriosFrota.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record DespesaVeiculoDTO(

        String id,

        @JsonProperty("id_filial")
        String idFilial,

        String data,

        @JsonProperty("id_veiculo")
        String idVeiculo,

        String tipo,

        String descricao,

        String observacao,

        @JsonProperty("quantidade_litros")
        String quantidadeLitros,

        @JsonProperty("valor_litro")
        String valorLitro,

        String valor,

        @JsonProperty("id_condutor")
        String idCondutor,

        String kilometragem

) {
}
