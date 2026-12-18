package br.com.siger.siger_api.service;

import br.com.siger.siger_api.dto.pdf.MetricsReportRequest;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.pdf.draw.LineSeparator;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.labels.StandardPieSectionLabelGenerator;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Service
public class PdfMetricsService {

    public ByteArrayInputStream generate(MetricsReportRequest metrics) {

        Document document = new Document(
                PageSize.A4, 40, 40, 45, 45);

        ByteArrayOutputStream out =
                new ByteArrayOutputStream();

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD, 20,
                    new Color(35, 55, 85));

            Font sectionFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD, 13,
                    new Color(35, 55, 85));

            Font textFont = FontFactory.getFont(
                    FontFactory.HELVETICA, 10);

            Font smallFont = FontFactory.getFont(
                    FontFactory.HELVETICA, 8,
                    Color.DARK_GRAY);

            // CABEÇALHO
            Paragraph title = new Paragraph(
                    "RELATÓRIO DE MÉTRICAS",
                    titleFont);

            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(8);
            document.add(title);

            Paragraph subtitle = new Paragraph(
                    "Indicadores de reuniões e tarefas",
                    textFont);

            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(8);
            document.add(subtitle);

            document.add(new LineSeparator());

            Paragraph generatedAt = new Paragraph(
                    "Gerado em: " +
                            LocalDateTime.now().format(
                                    DateTimeFormatter.ofPattern(
                                            "dd/MM/yyyy HH:mm")),
                    smallFont);

            generatedAt.setSpacingBefore(8);
            generatedAt.setSpacingAfter(12);
            document.add(generatedAt);

            // 1. VISÃO GERAL
            addSection(document,
                    "1. VISÃO GERAL", sectionFont);

            PdfPTable general = new PdfPTable(
                    new float[]{3, 2});

            general.setWidthPercentage(100);
            general.setSpacingAfter(10);

            addHeader(general, "Indicador");
            addHeader(general, "Resultado");

            addRow(general, "Total de reuniões",
                    number(metrics.getTotalMeetings()));

            addRow(general, "Comparecimento geral",
                    percent(metrics.getAttendanceBackend()));

            addRow(general, "Tempo médio - backend",
                    minutes(metrics.getAverageBackend()));

            addRow(general, "Duração média local",
                    minutes(metrics.getAverageLocal()));

            addRow(general, "Taxa de conclusão",
                    percent(metrics.getTaxaConclusao()));

            document.add(general);

            // 2. EVOLUÇÃO MENSAL
            addSection(document,
                    "2. EVOLUÇÃO MENSAL", sectionFont);

            addMonthlyTable(document,
                    "Reuniões por mês",
                    metrics.getReunioesPorMes(),
                    "Mês", "Quantidade", textFont);

            addMonthlyTable(document,
                    "Comparecimento por mês",
                    metrics.getComparecimentoMes(),
                    "Mês", "Comparecimento", textFont,
                    true);

            addMonthlyTable(document,
                    "Duração média por mês",
                    metrics.getDuracaoMes(),
                    "Mês", "Duração média", textFont,
                    false, true);

            // 3. DISTRIBUIÇÃO POR STATUS
            addSection(document,
                    "3. DISTRIBUIÇÃO POR STATUS",
                    sectionFont);

            addStatusTable(document,
                    "Reuniões por status",
                    metrics.getReunioesPorStatus());

            addStatusTable(document,
                    "Tarefas por status",
                    metrics.getTarefasPorStatus());

            // 4. RESUMO QUANTITATIVO
            addSection(document,
                    "4. RESUMO DOS DADOS",
                    sectionFont);

            document.add(new Paragraph(
                    "Foram informadas " +
                            number(metrics.getTotalMeetings()) +
                            " reuniões. O comparecimento geral foi de " +
                            percent(metrics.getAttendanceBackend()) +
                            ", e a taxa de conclusão informada foi de " +
                            percent(metrics.getTaxaConclusao()) + ".",
                    textFont));

            Paragraph note = new Paragraph(
                    "Observação: os indicadores deste relatório " +
                            "foram recebidos da aplicação cliente. " +
                            "O resumo não representa uma auditoria " +
                            "independente dos dados de origem.",
                    smallFont);

            note.setSpacingBefore(10);
            document.add(note);

            document.close();

        } catch (Exception e) {
            if (document.isOpen()) {
                document.close();
            }

            throw new IllegalStateException(
                    "Erro ao gerar relatório de métricas", e);
        }

        return new ByteArrayInputStream(out.toByteArray());
    }


    public ByteArrayInputStream generateWithGraphics(MetricsReportRequest metrics) {

        Document document = new Document(
                PageSize.A4, 36, 36, 35, 35);

        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD, 19,
                    new Color(35, 55, 85));

            Font sectionFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD, 12,
                    new Color(35, 55, 85));

            Font smallFont = FontFactory.getFont(
                    FontFactory.HELVETICA, 9,
                    Color.DARK_GRAY);

            // CABEÇALHO
            Paragraph title = new Paragraph(
                    "RELATÓRIO DE DESEMPENHO", titleFont);

            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(4);
            document.add(title);

            Paragraph subtitle = new Paragraph(
                    "Indicadores de reuniões e tarefas", smallFont);

            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(12);
            document.add(subtitle);

            // INDICADORES PRINCIPAIS
            addSection(document, "RESUMO EXECUTIVO", sectionFont);

            PdfPTable kpis = new PdfPTable(2);
            kpis.setWidthPercentage(100);
            kpis.setSpacingAfter(12);

            addKpi(kpis, "TOTAL DE REUNIÕES",
                    number(metrics.getTotalMeetings()));

            addKpi(kpis, "COMPARECIMENTO",
                    percent(metrics.getAttendanceBackend()));

            addKpi(kpis, "MÉDIA BACKEND",
                    minutes(metrics.getAverageBackend()));

            addKpi(kpis, "MÉDIA LOCAL",
                    minutes(metrics.getAverageLocal()));

            addKpi(kpis, "TAXA DE CONCLUSÃO",
                    percent(metrics.getTaxaConclusao()));

            document.add(kpis);

            // GRÁFICOS MENSAIS
            addSection(document, "EVOLUÇÃO MENSAL", sectionFont);

            addMonthlyChart(
                    document,
                    "Reuniões por mês",
                    metrics.getReunioesPorMes(),
                    "Reuniões",
                    false
            );

            addMonthlyChart(
                    document,
                    "Comparecimento mensal",
                    metrics.getComparecimentoMes(),
                    "Comparecimento (%)",
                    true
            );

            addMonthlyChart(
                    document,
                    "Duração média por mês",
                    metrics.getDuracaoMes(),
                    "Minutos",
                    false
            );

            Paragraph espaco = new Paragraph(" ");
            espaco.setLeading(40f);
            espaco.setSpacingAfter(0f);

            document.add(espaco);

//            addSection(
//                    document,
//                    "HORÁRIOS COM MAIOR COMPARECIMENTO MENSAL",
//                    sectionFont
//            );
//
//            addMonthlyChart(
//                    document,
//                    "Comparecimento por mês e horário",
//                    metrics.getComparecimentoPorHorarioMes(),
//                    "Participantes presentes",
//                    false
//            );

            addSection(
                    document,
                    "FREQUÊNCIA DOS HORÁRIOS DAS REUNIÕES",
                    sectionFont
            );

            addMonthlyChart(
                    document,
                    "Quantidade de reuniões por horário",
                    metrics.getFrequenciaPorHorario(),
                    "Reuniões",
                    false
            );

            document.newPage();

            // DISTRIBUIÇÃO POR STATUS
            addSection(document, "DISTRIBUIÇÃO POR STATUS",
                    sectionFont);

            addStatusChart(
                    document,
                    "Status das reuniões",
                    metrics.getReunioesPorStatus()
            );

            addStatusChart(
                    document,
                    "Status das tarefas",
                    metrics.getTarefasPorStatus()
            );

            // RODAPÉ INFORMATIVO
            Paragraph footer = new Paragraph(
                    "Relatório gerado em " +
                            java.time.LocalDateTime.now().format(
                                    java.time.format.DateTimeFormatter
                                            .ofPattern("dd/MM/yyyy HH:mm")),
                    smallFont
            );

            footer.setSpacingBefore(12);
            document.add(footer);

            document.close();

        } catch (Exception e) {
            if (document.isOpen()) {
                document.close();
            }

            throw new IllegalStateException(
                    "Erro ao gerar relatório de métricas", e);
        }

        return new ByteArrayInputStream(out.toByteArray());
    }


    private void addKpi(
            PdfPTable table,
            String label,
            String value) {

        Font labelFont = FontFactory.getFont(
                FontFactory.HELVETICA, 8,
                new Color(90, 100, 115));

        Font valueFont = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD, 15,
                new Color(35, 55, 85));

        PdfPCell cell = new PdfPCell();
        cell.setPadding(10);
        cell.setBorderColor(new Color(220, 226, 234));
        cell.setBackgroundColor(new Color(247, 249, 252));

        cell.addElement(new Paragraph(label, labelFont));

        Paragraph result = new Paragraph(value, valueFont);
        result.setSpacingBefore(5);
        cell.addElement(result);

        table.addCell(cell);
    }

    private void addMonthlyChart(
            Document document,
            String title,
            Map<String, ? extends Number> values,
            String seriesName,
            boolean isLine) throws Exception {

        if (values == null || values.isEmpty()) {
            document.add(new Paragraph(
                    title + " — Sem dados disponíveis."));
            return;
        }

        DefaultCategoryDataset dataset =
                new DefaultCategoryDataset();

        for (Map.Entry<String, ? extends Number> entry
                : values.entrySet()) {

            Number value = entry.getValue() == null
                    ? 0 : entry.getValue();

            dataset.addValue(
                    value, seriesName, entry.getKey());
        }

        JFreeChart chart = isLine
                ? ChartFactory.createLineChart(
                title,
                "Mês",
                seriesName,
                dataset,
                PlotOrientation.VERTICAL,
                false, true, false)
                : ChartFactory.createBarChart(
                title,
                "Mês",
                seriesName,
                dataset,
                PlotOrientation.VERTICAL,
                false, true, false);

        styleChart(chart);

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setRangeGridlinePaint(new Color(220, 226, 234));

        if (isLine) {
            plot.getRangeAxis().setRange(0.0, 100.0);

            plot.setRenderer(
                    new org.jfree.chart.renderer.category
                            .LineAndShapeRenderer(true, true));
        } else {
            BarRenderer renderer =
                    (BarRenderer) plot.getRenderer();

            renderer.setSeriesPaint(
                    0, new Color(59, 130, 246));

            renderer.setBarPainter(
                    new org.jfree.chart.renderer.category
                            .StandardBarPainter());

            renderer.setMaximumBarWidth(0.10);
            renderer.setItemMargin(0.20);
        }

        addChartImage(document, chart);
    }

    private void addStatusChart(
            Document document,
            String title,
            Map<String, Long> statuses) throws Exception {

        if (statuses == null || statuses.isEmpty()) {
            document.add(new Paragraph(
                    title + " — Sem dados disponíveis."));
            return;
        }

        DefaultPieDataset<String> dataset =
                new DefaultPieDataset<>();

        for (Map.Entry<String, Long> entry
                : statuses.entrySet()) {

            long value = entry.getValue() == null
                    ? 0 : entry.getValue();

            if (value > 0) {
                dataset.setValue(entry.getKey(), value);
            }
        }

        if (dataset.getItemCount() == 0) {
            document.add(new Paragraph(
                    title + " — Não há valores positivos."));
            return;
        }

        JFreeChart chart = ChartFactory.createPieChart(
                title,
                dataset,
                true,
                true,
                false
        );

        styleChart(chart);

        PiePlot<String> plot =
                (PiePlot<String>) chart.getPlot();

        plot.setLabelGenerator(
                new StandardPieSectionLabelGenerator(
                        "{0}: {1} ({2})"));

        plot.setBackgroundPaint(Color.WHITE);
        plot.setOutlineVisible(false);

        Color[] colors = {
                new Color(59, 130, 246),
                new Color(34, 197, 94),
                new Color(239, 68, 68),
                new Color(245, 158, 11),
                new Color(139, 92, 246),
                new Color(20, 184, 166)
        };

        for (int i = 0; i < dataset.getItemCount(); i++) {
            plot.setSectionPaint(
                    dataset.getKey(i),
                    colors[i % colors.length]);
        }

        addChartImage(document, chart);
    }

    private void styleChart(JFreeChart chart) {

        chart.setBackgroundPaint(Color.WHITE);
        chart.setAntiAlias(true);

        chart.getTitle().setFont(
                new java.awt.Font(
                        "SansSerif",
                        java.awt.Font.BOLD,
                        14));

        chart.getTitle().setPaint(
                new Color(35, 55, 85));

        chart.getPlot().setBackgroundPaint(Color.WHITE);
        chart.getPlot().setOutlineVisible(false);
    }


    private void addChartImage(
            Document document,
            JFreeChart chart) throws Exception {

        ByteArrayOutputStream imageOut =
                new ByteArrayOutputStream();

        ChartUtils.writeChartAsPNG(
                imageOut, chart, 800, 340);

        Image image = Image.getInstance(
                imageOut.toByteArray());

        image.scaleToFit(460, 200);
        image.setAlignment(Element.ALIGN_CENTER);
        image.setSpacingBefore(2);
        image.setSpacingAfter(5);

        document.add(image);
    }


    private void addSection(
            Document document,
            String title,
            Font font) throws DocumentException {

        Paragraph section = new Paragraph(title, font);
        section.setSpacingBefore(14);
        section.setSpacingAfter(8);
        document.add(section);
    }

    private void addHeader(
            PdfPTable table, String value) {

        Font font = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD, 9);

        PdfPCell cell = new PdfPCell(
                new Phrase(value, font));

        cell.setBackgroundColor(
                new Color(225, 232, 240));

        cell.setPadding(7);
        table.addCell(cell);
    }

    private void addRow(
            PdfPTable table,
            String label,
            String value) {

        PdfPCell left = new PdfPCell(
                new Phrase(label));

        PdfPCell right = new PdfPCell(
                new Phrase(value));

        left.setPadding(6);
        right.setPadding(6);

        table.addCell(left);
        table.addCell(right);
    }

    private void addMonthlyTable(
            Document document,
            String title,
            Map<String, ? extends Number> values,
            String firstHeader,
            String secondHeader,
            Font font) throws DocumentException {

        addMonthlyTable(document, title, values,
                firstHeader, secondHeader, font,
                false, false);
    }

    private void addMonthlyTable(
            Document document,
            String title,
            Map<String, ? extends Number> values,
            String firstHeader,
            String secondHeader,
            Font font,
            boolean isPercent) throws DocumentException {

        addMonthlyTable(document, title, values,
                firstHeader, secondHeader, font,
                isPercent, false);
    }

    private void addMonthlyTable(
            Document document,
            String title,
            Map<String, ? extends Number> values,
            String firstHeader,
            String secondHeader,
            Font font,
            boolean isPercent,
            boolean isDuration) throws DocumentException {

        Paragraph heading = new Paragraph(title, font);
        heading.setSpacingBefore(6);
        heading.setSpacingAfter(5);
        document.add(heading);

        PdfPTable table = new PdfPTable(
                new float[]{2, 2});

        table.setWidthPercentage(100);

        addHeader(table, firstHeader);
        addHeader(table, secondHeader);

        if (values != null && !values.isEmpty()) {
            for (Map.Entry<String, ? extends Number> entry
                    : values.entrySet()) {

                table.addCell(cell(entry.getKey()));

                String value;

                if (isPercent) {
                    value = percent(decimal(entry.getValue()));
                } else if (isDuration) {
                    value = minutes(decimal(entry.getValue()));
                } else {
                    value = number(entry.getValue());
                }

                table.addCell(cell(value));
            }
        } else {
            PdfPCell empty = new PdfPCell(
                    new Phrase("Nenhum dado informado"));

            empty.setColspan(2);
            empty.setPadding(7);
            table.addCell(empty);
        }

        table.setSpacingAfter(8);
        document.add(table);
    }

    private void addStatusTable(
            Document document,
            String title,
            Map<String, Long> statuses)
            throws DocumentException {

        Font font = FontFactory.getFont(
                FontFactory.HELVETICA, 10);

        Paragraph heading = new Paragraph(title, font);
        heading.setSpacingBefore(5);
        heading.setSpacingAfter(5);
        document.add(heading);

        PdfPTable table = new PdfPTable(
                new float[]{3, 2, 2});

        table.setWidthPercentage(100);

        addHeader(table, "Status");
        addHeader(table, "Quantidade");
        addHeader(table, "Percentual");

        long total = 0;

        if (statuses != null) {
            for (Long value : statuses.values()) {
                if (value != null) {
                    total += value;
                }
            }
        }

        if (statuses == null || statuses.isEmpty()) {
            PdfPCell empty = new PdfPCell(
                    new Phrase("Nenhum dado informado"));

            empty.setColspan(3);
            empty.setPadding(7);
            table.addCell(empty);
        } else {
            for (Map.Entry<String, Long> entry
                    : statuses.entrySet()) {

                long quantity = entry.getValue() == null
                        ? 0 : entry.getValue();

                addRow3(table,
                        entry.getKey(),
                        String.valueOf(quantity),
                        total == 0 ? "0,00%" :
                                BigDecimal.valueOf(quantity)
                                        .multiply(BigDecimal.valueOf(100))
                                        .divide(
                                                BigDecimal.valueOf(total),
                                                2,
                                                RoundingMode.HALF_UP)
                                        .toPlainString() + "%");
            }
        }

        table.setSpacingAfter(8);
        document.add(table);
    }

    private void addRow3(
            PdfPTable table,
            String first,
            String second,
            String third) {

        table.addCell(cell(first));
        table.addCell(cell(second));
        table.addCell(cell(third));
    }

    private PdfPCell cell(String value) {
        PdfPCell cell = new PdfPCell(
                new Phrase(value == null ? "-" : value));

        cell.setPadding(6);
        return cell;
    }

    private String number(Number value) {
        return value == null ? "0" : value.toString();
    }

    private BigDecimal decimal(Number value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }

        return new BigDecimal(value.toString());
    }

    private String percent(BigDecimal value) {
        if (value == null) {
            return "Não informado";
        }

        return value.setScale(
                        2, RoundingMode.HALF_UP)
                .toPlainString()
                .replace(".", ",") + "%";
    }

    private String minutes(BigDecimal value) {
        if (value == null) {
            return "Não informado";
        }

        return value.setScale(
                        2, RoundingMode.HALF_UP)
                .toPlainString()
                .replace(".", ",") + " min";
    }
}
