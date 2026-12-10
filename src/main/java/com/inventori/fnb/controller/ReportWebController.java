package com.inventori.fnb.controller;

import com.inventori.fnb.service.ReportExportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

@Controller
@RequestMapping("/reports")
public class ReportWebController {
    private final ReportExportService reports;
    public ReportWebController(ReportExportService reports) { this.reports = reports; }

    @GetMapping("/best-sellers")
    public String bestSellers(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                              Model model) {
        LocalDate end = endDate == null ? LocalDate.now() : endDate;
        LocalDate start = startDate == null ? end.minusDays(30) : startDate;
        model.addAttribute("startDate", start); model.addAttribute("endDate", end);
        model.addAttribute("rows", reports.bestSellers(start, end));
        return "reports/best-sellers";
    }

    @GetMapping("/expiring")
    public String expiring(@RequestParam(defaultValue = "7") int days, Model model) {
        model.addAttribute("days", days); model.addAttribute("rows", reports.expiringBatches(days));
        return "reports/expiring";
    }

    @GetMapping(value = "/best-sellers.csv", produces = "text/csv")
    public ResponseEntity<byte[]> bestSellerCsv(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return download(reports.bestSellerCsv(startDate, endDate), "best-sellers.csv", new MediaType("text", "csv"));
    }

    @GetMapping(value = "/best-sellers.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> bestSellerPdf(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return download(reports.bestSellerPdf(startDate, endDate), "best-sellers.pdf", MediaType.APPLICATION_PDF);
    }

    @GetMapping(value = "/expiring.csv", produces = "text/csv")
    public ResponseEntity<byte[]> expiringCsv(@RequestParam(defaultValue = "7") int days) {
        return download(reports.expiringCsv(days), "expiring-batches.csv", new MediaType("text", "csv"));
    }

    @GetMapping(value = "/expiring.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> expiringPdf(@RequestParam(defaultValue = "7") int days) {
        return download(reports.expiringPdf(days), "expiring-batches.pdf", MediaType.APPLICATION_PDF);
    }

    private ResponseEntity<byte[]> download(byte[] bytes, String filename, MediaType type) {
        return ResponseEntity.ok().contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .body(bytes);
    }
}
