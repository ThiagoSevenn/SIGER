package br.com.siger.siger_api.service;

import br.com.siger.siger_api.model.Meeting;
import br.com.siger.siger_api.model.MeetingMinutes;
import br.com.siger.siger_api.repository.MeetingMinutesRepository;

import br.com.siger.siger_api.repository.MeetingRepository;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.pdf.draw.LineSeparator;

import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class PdfMeetingMinutesService {

    private static final Color PRIMARY = new Color(44, 62, 80);
    private static final Color LIGHT_GRAY = new Color(242, 244, 247);
    private static final Color BORDER_COLOR = new Color(220, 225, 230);
    private static final Color TEXT_COLOR = new Color(55, 65, 75);

    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private static final DateTimeFormatter GENERATED_AT_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm:ss");

    private final MeetingMinutesRepository meetingMinutesRepository;

    private final MeetingRepository meetingRepository;

    public PdfMeetingMinutesService(MeetingMinutesRepository meetingMinutesRepository, MeetingRepository meetingRepository) {
        this.meetingMinutesRepository = meetingMinutesRepository;
        this.meetingRepository = meetingRepository;
    }

    public ByteArrayInputStream generate(Long meetingId) {

        Meeting reuniao = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new RuntimeException("Reunião não encontrada"));

        MeetingMinutes ata = meetingMinutesRepository
                .findCurrentByMeetingId(meetingId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Ata da reunião não encontrada."
                        )
                );

        Document document = new Document(
                PageSize.A4,
                40,
                40,
                45,
                45
        );

        ByteArrayOutputStream outputStream =
                new ByteArrayOutputStream();

        try {
            PdfWriter.getInstance(document, outputStream);
            document.open();

            Font titleFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    20,
                    PRIMARY
            );

            Font subtitleFont = FontFactory.getFont(
                    FontFactory.HELVETICA,
                    10,
                    Color.GRAY
            );

            Font sectionFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    12,
                    PRIMARY
            );

            Font bodyFont = FontFactory.getFont(
                    FontFactory.HELVETICA,
                    10,
                    TEXT_COLOR
            );

            Font smallFont = FontFactory.getFont(
                    FontFactory.HELVETICA,
                    8,
                    Color.GRAY
            );

            // Cabeçalho
            Paragraph title = new Paragraph(
                    "ATA DE REUNIÃO",
                    titleFont
            );

            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(6);
            document.add(title);

            Paragraph subtitle = new Paragraph(
                    safe(ata.getMeeting().getTitle()),
                    subtitleFont
            );

            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(12);
            document.add(subtitle);

            document.add(new LineSeparator(
                    1,
                    100,
                    BORDER_COLOR,
                    Element.ALIGN_CENTER,
                    0
            ));

            document.add(new Paragraph(" "));

            // 1. Informações gerais
            addSection(
                    document,
                    "1. INFORMAÇÕES GERAIS",
                    sectionFont
            );

            PdfPTable meetingTable = new PdfPTable(
                    new float[]{1, 1}
            );

            meetingTable.setWidthPercentage(100);
            meetingTable.setSpacingAfter(12);

            addInfoCell(
                    meetingTable,
                    "Título da reunião",
                    safe(ata.getMeeting().getTitle()),
                    bodyFont
            );

            addInfoCell(
                    meetingTable,
                    "Data da reunião",
                    formatDateTime(
                            ata.getMeeting().getEstimatedMeetingDate()
                    ),
                    bodyFont
            );

            addInfoCell(
                    meetingTable,
                    "Local",
                    safe(ata.getMeeting().getLocation()),
                    bodyFont
            );

            addInfoCell(
                    meetingTable,
                    "Duração",
                    ata.getMeeting().getDuration() == null
                            ? "Não informada"
                            : ata.getMeeting().getDuration() + " minutos",
                    bodyFont
            );

            addInfoCell(
                    meetingTable,
                    "Status",
                    ata.getMeeting().getStatus() == null
                            ? "Não informado"
                            : ata.getMeeting().getStatus().name(),
                    bodyFont
            );

            addInfoCell(
                    meetingTable,
                    "Responsável",
                    ata.getMeeting().getUser() == null
                            ? "Não informado"
                            : safe(ata.getMeeting().getUser().getName()),
                    bodyFont
            );

            document.add(meetingTable);

            // 2. Objetivos
            addSection(
                    document,
                    "2. OBJETIVOS",
                    sectionFont
            );

            addTextBlock(
                    document,
                    safe(ata.getObjectives()),
                    bodyFont
            );

            // 3. Descrição
            addSection(
                    document,
                    "3. DESCRIÇÃO DA REUNIÃO",
                    sectionFont
            );

            addTextBlock(
                    document,
                    safe(reuniao.getDescription()),
                    bodyFont
            );

            // 4. Participantes
            addSection(
                    document,
                    "4. PARTICIPANTES",
                    sectionFont
            );

            if (reuniao.getParticipants() == null
                    || reuniao.getParticipants().isEmpty()) {

                addTextBlock(
                        document,
                        "Nenhum participante registrado.",
                        bodyFont
                );

            } else {
                PdfPTable participantsTable =
                        new PdfPTable(new float[]{0.15f, 0.70f, 0.15f});

                participantsTable.setWidthPercentage(100);
                participantsTable.setSpacingAfter(12);

                addHeaderCell(
                        participantsTable,
                        "Nº",
                        sectionFont
                );

                addHeaderCell(
                        participantsTable,
                        "Participante",
                        sectionFont
                );

                addHeaderCell(
                        participantsTable,
                        "Status",
                        sectionFont
                );

                int index = 1;

                for (var participant : reuniao.getParticipants()) {
                    addBodyCell(
                            participantsTable,
                            String.valueOf(index++),
                            bodyFont
                    );

                    String participantName =
                            participant.getUser() == null
                                    ? "Não informado"
                                    : safe(
                                    participant.getUser().getName()
                            );

                    String participantStatus =
                            participant.getParticipation() == null
                                    ? "Não informado"
                                    : safe(
                                    participant.getParticipation().getDescription());

                    addBodyCell(
                            participantsTable,
                            participantName,
                            bodyFont
                    );

                    addBodyCell(
                            participantsTable,
                            participantStatus,
                            bodyFont
                    );
                }

                document.add(participantsTable);
            }

            // 5. Tópicos abordados
            addSection(
                    document,
                    "5. TÓPICOS ABORDADOS",
                    sectionFont
            );

            if (ata.getTopics() == null
                    || ata.getTopics().isEmpty()) {

                addTextBlock(
                        document,
                        "Nenhum tópico registrado.",
                        bodyFont
                );

            } else {
                PdfPTable topicsTable =
                        new PdfPTable(new float[]{0.15f, 0.85f});

                topicsTable.setWidthPercentage(100);
                topicsTable.setSpacingAfter(12);

                addHeaderCell(
                        topicsTable,
                        "Nº",
                        sectionFont
                );

                addHeaderCell(
                        topicsTable,
                        "Tópico",
                        sectionFont
                );

                int index = 1;

                for (var topic : ata.getTopics()) {
                    addBodyCell(
                            topicsTable,
                            String.valueOf(index++),
                            bodyFont
                    );

                    addBodyCell(
                            topicsTable,
                            safe(topic.getTitle()),
                            bodyFont
                    );
                }

                document.add(topicsTable);
            }

            // 6. Decisões
            addSection(
                    document,
                    "6. DECISÕES",
                    sectionFont
            );

            addTextBlock(
                    document,
                    safe(ata.getDecision()),
                    bodyFont
            );

            // 7. Observações
            addSection(
                    document,
                    "7. OBSERVAÇÕES",
                    sectionFont
            );

            addTextBlock(
                    document,
                    safe(ata.getNotes()),
                    bodyFont
            );

            // Rodapé informativo
            document.add(new Paragraph(" "));

            document.add(new LineSeparator(
                    0.8f,
                    100,
                    BORDER_COLOR,
                    Element.ALIGN_CENTER,
                    0
            ));

            Paragraph metadata = new Paragraph(
                    "Versão: " + safe(ata.getVersion())
                            + " | "
                            + "Atual: " + safe(ata.getIsCurrent())
                            + " | "
                            + "Gerado em: "
                            + LocalDateTime.now()
                            .format(GENERATED_AT_FORMAT),
                    smallFont
            );

            metadata.setAlignment(Element.ALIGN_RIGHT);
            metadata.setSpacingBefore(8);

            document.add(metadata);

            document.close();

            return new ByteArrayInputStream(
                    outputStream.toByteArray()
            );

        } catch (RuntimeException e) {

            if (document.isOpen()) {
                document.close();
            }

            throw new RuntimeException(
                    "Erro ao gerar o PDF da ata da reunião.",
                    e
            );

        }
    }

    private void addSection(
            Document document,
            String title,
            Font font
    ) throws DocumentException {

        Paragraph paragraph = new Paragraph(title, font);

        paragraph.setSpacingBefore(10);
        paragraph.setSpacingAfter(7);

        document.add(paragraph);
    }

    private void addTextBlock(
            Document document,
            String text,
            Font font
    ) throws DocumentException {

        Paragraph paragraph = new Paragraph(text, font);

        paragraph.setLeading(15);
        paragraph.setSpacingAfter(12);

        document.add(paragraph);
    }

    private void addInfoCell(
            PdfPTable table,
            String label,
            String value,
            Font font
    ) {

        PdfPCell cell = new PdfPCell();

        Font labelFont = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD,
                9,
                PRIMARY
        );

        Font valueFont = FontFactory.getFont(
                FontFactory.HELVETICA,
                10,
                TEXT_COLOR
        );

        Paragraph labelParagraph = new Paragraph(
                label,
                labelFont
        );

        Paragraph valueParagraph = new Paragraph(
                value,
                valueFont
        );

        labelParagraph.setSpacingAfter(4);

        cell.addElement(labelParagraph);
        cell.addElement(valueParagraph);

        cell.setBackgroundColor(LIGHT_GRAY);
        cell.setBorderColor(BORDER_COLOR);
        cell.setBorderWidth(0.6f);
        cell.setPadding(9);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        table.addCell(cell);
    }

    private void addHeaderCell(
            PdfPTable table,
            String text,
            Font font
    ) {

        PdfPCell cell = new PdfPCell(
                new Phrase(text, font)
        );

        cell.setBackgroundColor(LIGHT_GRAY);
        cell.setBorderColor(BORDER_COLOR);
        cell.setBorderWidth(0.6f);
        cell.setPadding(7);
        cell.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        table.addCell(cell);
    }

    private void addBodyCell(
            PdfPTable table,
            String text,
            Font font
    ) {

        PdfPCell cell = new PdfPCell(
                new Phrase(text, font)
        );

        cell.setBorderColor(BORDER_COLOR);
        cell.setBorderWidth(0.5f);
        cell.setPadding(7);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        table.addCell(cell);
    }

    private String safe(Object value) {
        if (value == null) {
            return "Não informado";
        }

        String text = value.toString().trim();

        return text.isEmpty() ? "Não informado" : text;
    }

    private String formatDateTime(LocalDateTime dateTime) {
        if (dateTime == null) {
            return "Não informada";
        }

        return dateTime.format(DATE_TIME_FORMAT);
    }
}