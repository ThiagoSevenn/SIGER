package br.com.siger.siger_api.dto.pdf;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Data
@NoArgsConstructor
public class MetricsReportRequest {

    // Indicadores gerais
    private Long totalMeetings;
    private BigDecimal attendanceBackend;
    private BigDecimal averageBackend;
    private BigDecimal averageLocal;
    private BigDecimal taxaConclusao;

    // Evolução mensal
    private Map<String, Long> reunioesPorMes =
            new LinkedHashMap<>();

    private Map<String, BigDecimal> comparecimentoMes =
            new LinkedHashMap<>();

    private Map<String, BigDecimal> duracaoMes =
            new LinkedHashMap<>();

    private Map<String, Long> comparecimentoPorHorarioMes =
            new LinkedHashMap<>();

    private Map<String, Long> frequenciaPorHorario =
            new LinkedHashMap<>();

    // Distribuição por status
    private Map<String, Long> reunioesPorStatus =
            new LinkedHashMap<>();

    private Map<String, Long> tarefasPorStatus =
            new LinkedHashMap<>();
}