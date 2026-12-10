package com.inventori.fnb.restcontroller;

import com.inventori.fnb.service.ReportExportService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports/stock-movements")
public class ReportExportRestController {
    private final ReportExportService reports;
    public ReportExportRestController(ReportExportService reports) { this.reports = reports; }

    @GetMapping(value = "/export.csv", produces = "text/csv")
    public ResponseEntity<byte[]> csv() {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename("stock-movements.csv").build().toString())
                .contentType(new MediaType("text", "csv")).body(reports.stockMovementCsv());
    }

    @GetMapping(value = "/export.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf() {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename("stock-movements.pdf").build().toString())
                .contentType(MediaType.APPLICATION_PDF).body(reports.stockMovementPdf());
    }
}
