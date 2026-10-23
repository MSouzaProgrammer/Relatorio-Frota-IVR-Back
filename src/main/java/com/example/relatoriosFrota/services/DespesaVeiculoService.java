
package com.example.relatoriosFrota.services;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.ObjectMapper;

import com.example.relatoriosFrota.dto.DespesaVeiculoDTO;
import com.example.relatoriosFrota.dto.RespostaDespesasDTO;
import com.example.relatoriosFrota.entities.FormularioCombustivel;
import com.example.relatoriosFrota.entities.FormularioManutencao;
import com.example.relatoriosFrota.enuns.Despesa;
import com.example.relatoriosFrota.enuns.ManutencaoTipos;
import com.example.relatoriosFrota.repository.FormularioCombustivelRepository;
import com.example.relatoriosFrota.repository.MotoristaRepository;
import com.example.relatoriosFrota.repository.VeiculoRepository;
import com.example.relatoriosFrota.repository.ManutencaoRepository;

@Service
public class DespesaVeiculoService {

    private static final Logger log =
            LoggerFactory.getLogger(DespesaVeiculoService.class);

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    private final FormularioCombustivelRepository formularioCombustivelRepository;
    private final VeiculoRepository veiculoRepository;
    private final MotoristaRepository motoristaRepository;
    private final ManutencaoRepository manutencaoRepository;

    public DespesaVeiculoService(
            ObjectMapper objectMapper,
            VeiculoRepository veiculoRepository,
            MotoristaRepository motoristaRepository,
            ManutencaoRepository manutencaoRepository,
            FormularioCombustivelRepository formularioCombustivelRepository,
            @Value("${IXC_URL}") String baseUrl,
            @Value("${IXC_USUARIO}") String usuario,
            @Value("${IXC_TOKEN}") String senha) {

        this.objectMapper = objectMapper;
        this.veiculoRepository = veiculoRepository;
        this.motoristaRepository = motoristaRepository;
        this.manutencaoRepository = manutencaoRepository;
        this.formularioCombustivelRepository = formularioCombustivelRepository;

        String credenciais = usuario + ":" + senha;
        String autenticacao = Base64.getEncoder()
                .encodeToString(
                        credenciais.getBytes(StandardCharsets.UTF_8));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(
                        HttpHeaders.CONTENT_TYPE,
                        MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader("ixcsoft", "listar")
                .defaultHeader(
                        HttpHeaders.AUTHORIZATION,
                        "Basic " + autenticacao)
                .build();
    }

    public List<DespesaVeiculoDTO> buscarDespesas(
            int pagina,
            int registrosPorPagina,
            String data) {

        String dataFiltro = normalizarData(data);

        Map<String, String> corpo = new LinkedHashMap<>();

        corpo.put("page", String.valueOf(pagina));
        corpo.put("rp", String.valueOf(registrosPorPagina));
        corpo.put("sortname", "veiculos_despesas.id");
        corpo.put("sortorder", "desc");
        corpo.put("query", "");
        corpo.put("qtype", "veiculos_despesas.id");
        corpo.put("oper", "L");

        corpo.put(
                "grid_param",
                "[{\"TB\":\"veiculos_despesas.data\","
                        + "\"display\":\"Data cadastro\","
                        + "\"OP\":\"L\","
                        + "\"P\":\"" + dataFiltro + "\","
                        + "\"C\":\"AND\","
                        + "\"G\":\"_veiculos_despesas.data\"}]");

        corpo.put("grid_param2", "false");
        corpo.put("display", "ID despesa");

        String json = restClient.post()
                .uri("/veiculos_despesas")
                .body(corpo)
                .retrieve()
                .body(String.class);

        if (json == null || json.isBlank()) {
            log.warn("IXC retornou resposta vazia para {}", dataFiltro);
            return List.of();
        }

        try {
            RespostaDespesasDTO resposta =
                    objectMapper.readValue(json, RespostaDespesasDTO.class);

            if (resposta == null || resposta.registros() == null) {
                log.warn("Resposta do IXC sem registros: {}", json);
                return List.of();
            }

            log.info(
                    "IXC retornou {} despesas para {}",
                    resposta.registros().size(),
                    dataFiltro);

            return resposta.registros();

        } catch (Exception e) {
            throw new RuntimeException(
                    "Erro ao converter a resposta do IXC: " + json, e);
        }
    }

    public List<DespesaVeiculoDTO> buscarPrimeiraPagina(String data) {
        return buscarDespesas(1, 50, data);
    }

    public void SalvarRegistros(String data) {

        List<DespesaVeiculoDTO> despesas = buscarPrimeiraPagina(data);

        int salvas = 0;
        int ignoradas = 0;
        int erros = 0;

        // Evita processar duas vezes o mesmo ID na resposta atual do IXC.
        Set<Long> idsProcessados = new HashSet<>();

        log.info(
                "Iniciando importação de {} despesas para {}",
                despesas.size(),
                data);

        for (DespesaVeiculoDTO despesa : despesas) {
            try {
                if (despesa.id() == null || despesa.id().isBlank()) {
                    log.warn("Despesa ignorada: ID do IXC ausente");
                    ignoradas++;
                    continue;
                }

                long idIxc = Long.parseLong(despesa.id());

                if (idsProcessados.contains(idIxc)) {
                    log.info(
                            "Despesa IXC {} repetida na resposta; ignorando",
                            idIxc);
                    ignoradas++;
                    continue;
                }

                // COMBUSTÍVEL
                if ("C".equals(despesa.tipo())) {

                    if (formularioCombustivelRepository
                            .existsByIdIxcDespesa(idIxc)) {

                        log.info(
                                "Combustível IXC {} já cadastrado; ignorando",
                                idIxc);
                        idsProcessados.add(idIxc);
                        ignoradas++;
                        continue;
                    }

                    var veiculo = veiculoRepository.findByIdIxc(
                            Long.parseLong(despesa.idVeiculo()));

                    var motorista = motoristaRepository.findByIdIxc(
                            Long.parseLong(despesa.idCondutor()));

                    if (veiculo == null || motorista == null) {
                        log.warn(
                                "Combustível {} ignorado: veículo ou motorista não encontrado. Veículo={}, motorista={}",
                                idIxc,
                                despesa.idVeiculo(),
                                despesa.idCondutor());
                        ignoradas++;
                        continue;
                    }

                    FormularioCombustivel formulario =
                            new FormularioCombustivel();

                    formulario.setIdIxcDespesa(idIxc);
                    formulario.setVeiculo(veiculo);
                    formulario.setMotorista(motorista);
                    formulario.setDespesa(Despesa.ABASTECIMENTO);
                    formulario.setData(LocalDate.parse(despesa.data()));
                    formulario.setNovoKm(
                            converterLong(despesa.kilometragem()));
                    formulario.setValorUnitario(
                            converterDouble(despesa.valorLitro()) *100);
                    formulario.setValorTotal(
                            converterDouble(despesa.valor()) *100);
                    formulario.setQuantLitro(
                            converterDouble(despesa.quantidadeLitros()) *100);
                    formulario.setObservacao(despesa.observacao());

                    formularioCombustivelRepository.save(formulario);

                    idsProcessados.add(idIxc);
                    salvas++;

                    log.info("Combustível IXC {} salvo", idIxc);

                // MANUTENÇÃO OU LAVAGEM
                } else if ("M".equals(despesa.tipo())) {

                    /*
                     * No código atual, manutenção e lavagem são salvas
                     * em manutencaoRepository. Portanto, ambas devem
                     * verificar essa mesma tabela.
                     */
                    if (manutencaoRepository.existsByIdIxcDespesa(idIxc)) {
                        log.info(
                                "Manutenção/lavagem IXC {} já cadastrada; ignorando",
                                idIxc);
                        idsProcessados.add(idIxc);
                        ignoradas++;
                        continue;
                    }

                    boolean lavagem = "LAVAGEM VEICULAR".equalsIgnoreCase(
                            despesa.descricao() == null
                                    ? ""
                                    : despesa.descricao().trim());

                    var veiculo = veiculoRepository.findByIdIxc(
                            Long.parseLong(despesa.idVeiculo()));

                    var motorista = motoristaRepository.findByIdIxc(
                            Long.parseLong(despesa.idCondutor()));

                    if (veiculo == null || motorista == null) {
                        log.warn(
                                "Despesa {} ignorada: veículo ou motorista não encontrado. Veículo={}, motorista={}",
                                idIxc,
                                despesa.idVeiculo(),
                                despesa.idCondutor());
                        ignoradas++;
                        continue;
                    }

                    FormularioManutencao formulario =
                            new FormularioManutencao();

                    formulario.setIdIxcDespesa(idIxc);
                    formulario.setVeiculo(veiculo);
                    formulario.setMotorista(motorista);
                    formulario.setData(LocalDate.parse(despesa.data()));
                    formulario.setValorUnitario(
                            converterDouble(despesa.valorLitro()) *100);
                    formulario.setValorTotal(
                            converterDouble(despesa.valor()) *100);
                    formulario.setObservacao(despesa.observacao());

                    if (lavagem) {
                        formulario.setDespesa(Despesa.LAVAGEM);
                        formulario.setManutencaoTipos(null);
                        formulario.setNovoKm(null);
                    } else {
                        formulario.setDespesa(Despesa.MANUTENCAO);
                        formulario.setManutencaoTipos(
                                ManutencaoTipos.OUTROS);
                        formulario.setNovoKm(
                                converterLong(despesa.kilometragem()));
                    }

                    manutencaoRepository.save(formulario);

                    idsProcessados.add(idIxc);
                    salvas++;

                    log.info(
                            "{} IXC {} salvo",
                            lavagem ? "Lavagem" : "Manutenção",
                            idIxc);

                // PNEU
                } else if ("P".equals(despesa.tipo())) {

                    if (manutencaoRepository.existsByIdIxcDespesa(idIxc)) {
                        log.info(
                                "Despesa de pneu IXC {} já cadastrada; ignorando",
                                idIxc);
                        idsProcessados.add(idIxc);
                        ignoradas++;
                        continue;
                    }

                    var veiculo = veiculoRepository.findByIdIxc(
                            Long.parseLong(despesa.idVeiculo()));

                    var motorista = motoristaRepository.findByIdIxc(
                            Long.parseLong(despesa.idCondutor()));

                    if (veiculo == null || motorista == null) {
                        log.warn(
                                "Pneu {} ignorado: veículo ou motorista não encontrado. Veículo={}, motorista={}",
                                idIxc,
                                despesa.idVeiculo(),
                                despesa.idCondutor());
                        ignoradas++;
                        continue;
                    }

                    FormularioManutencao formulario =
                            new FormularioManutencao();

                    formulario.setIdIxcDespesa(idIxc);
                    formulario.setDespesa(Despesa.MANUTENCAO);
                    formulario.setManutencaoTipos(ManutencaoTipos.PNEU);
                    formulario.setVeiculo(veiculo);
                    formulario.setMotorista(motorista);
                    formulario.setData(LocalDate.parse(despesa.data()));
                    formulario.setObservacao(despesa.observacao());
                    formulario.setValorUnitario(
                            converterDouble(despesa.valorLitro()) *100);
                    formulario.setValorTotal(
                            converterDouble(despesa.valor()) *100);
                    formulario.setNovoKm(
                            converterLong(despesa.kilometragem()));

                    manutencaoRepository.save(formulario);

                    idsProcessados.add(idIxc);
                    salvas++;

                    log.info("Pneu IXC {} salvo", idIxc);

                } else {
                    log.warn(
                            "Despesa {} ignorada: tipo '{}' não tratado",
                            idIxc,
                            despesa.tipo());
                    ignoradas++;
                }

            } catch (Exception e) {
                erros++;

                log.error(
                        "Erro ao salvar despesa do IXC ID {}: {}",
                        despesa.id(),
                        e.getMessage(),
                        e);
            }
        }

        log.info(
                "Importação concluída. Recebidas: {}, salvas: {}, ignoradas: {}, erros: {}",
                despesas.size(),
                salvas,
                ignoradas,
                erros);
    }

    private String normalizarData(String data) {

        if (data == null || data.isBlank()) {
            throw new IllegalArgumentException(
                    "A data não pode ser vazia");
        }

        try {
            return LocalDate.parse(data).toString();
        } catch (DateTimeParseException ignored) {
            // Tenta dd-MM-yyyy.
        }

        try {
            return LocalDate.parse(
                    data,
                    DateTimeFormatter.ofPattern("dd-MM-yyyy")).toString();
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Data inválida: " + data
                            + ". Use yyyy-MM-dd ou dd-MM-yyyy.",
                    e);
        }
    }

    private Long converterLong(String valor) {

        if (valor == null || valor.isBlank()) {
            return 0L;
        }

        return new BigDecimal(valor).longValue();
    }

    private Double converterDouble(String valor) {
    if (valor == null || valor.isBlank()) {
        return 0.0;
    }

    return new BigDecimal(valor.replace(",", ".")).doubleValue();
}
}
