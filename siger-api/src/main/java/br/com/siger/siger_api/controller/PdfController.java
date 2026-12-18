package br.com.siger.siger_api.controller;

import br.com.siger.siger_api.dto.pdf.MetricsReportRequest;
import br.com.siger.siger_api.service.PdfMeetingMinutesService;
import br.com.siger.siger_api.service.PdfMetricsService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.io.ByteArrayInputStream;
import java.io.IOException;

@Tag(name = "Exportar PDF")
@RestController
@RequestMapping("/pdf")
public class PdfController {

    @Autowired
    private PdfMeetingMinutesService pdfService;

    @Autowired
    private PdfMetricsService pdfMetricsService;

    @PostMapping(value = "/metrics", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> exportMetrics(@RequestBody MetricsReportRequest request) throws IOException {

        ByteArrayInputStream pdf =
                pdfMetricsService.generate(request);

        HttpHeaders headers = new HttpHeaders();

        headers.setContentType(MediaType.APPLICATION_PDF);

        headers.setContentDispositionFormData(
                "attachment",
                "relatorio-metricas.pdf"
        );

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdf.readAllBytes());
    }

    @PostMapping(value = "/metrics/graphics", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> exportMetricsGraphics(@RequestBody MetricsReportRequest request) throws IOException {

        ByteArrayInputStream pdf =
                pdfMetricsService.generateWithGraphics(request);

        HttpHeaders headers = new HttpHeaders();

        headers.setContentType(MediaType.APPLICATION_PDF);

        headers.setContentDispositionFormData(
                "attachment",
                "relatorio-metricas.pdf"
        );

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdf.readAllBytes());
    }

    @GetMapping("/meeting/{meetingId:[0-9]+}")
    public ResponseEntity<InputStreamResource> exportMeetingMinutes(@PathVariable Long meetingId) {

        ByteArrayInputStream pdf =
                pdfService.generate(meetingId);

        HttpHeaders headers = new HttpHeaders();

        headers.add(
                "Content-Disposition",
                "inline; filename=ata-reuniao.pdf"
        );

        return ResponseEntity
                .ok()
                .headers(headers)
                .contentType(MediaType.APPLICATION_PDF)
                .body(new InputStreamResource(pdf));
    }

}
