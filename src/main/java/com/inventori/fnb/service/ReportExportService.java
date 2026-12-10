package com.inventori.fnb.service;

import com.inventori.fnb.entity.StockMovement;
import com.inventori.fnb.entity.ItemBatch;
import com.inventori.fnb.repository.BestSellerProjection;
import com.inventori.fnb.repository.ItemBatchRepository;
import com.inventori.fnb.repository.StockMovementRepository;
import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.opencsv.CSVWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.io.ByteArrayOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
public class ReportExportService {
    private final StockMovementRepository movements;
    private final ItemBatchRepository batches;
    public ReportExportService(StockMovementRepository movements, ItemBatchRepository batches) { this.movements = movements; this.batches = batches; }

    @Transactional(readOnly = true)
    public List<BestSellerProjection> bestSellers(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) throw new IllegalArgumentException("Rentang tanggal laporan tidak valid");
        ZoneId zone = ZoneId.systemDefault();
        Instant start = startDate.atStartOfDay(zone).toInstant();
        Instant end = endDate.plusDays(1).atStartOfDay(zone).toInstant();
        return movements.findBestSellers(start, end, List.of(StockMovement.Type.OUT_MANUAL, StockMovement.Type.OUT_PACKAGE_ORDER));
    }

    @Transactional(readOnly = true)
    public List<ItemBatch> expiringBatches(int days) {
        if (!List.of(7, 14, 30).contains(days)) throw new IllegalArgumentException("Rentang hari harus 7, 14, atau 30");
        return batches.findByRemainingQtyGreaterThanAndExpiredDateLessThanEqualOrderByExpiredDateAscIdAsc(
                java.math.BigDecimal.ZERO, LocalDate.now().plusDays(days));
    }

    @Transactional(readOnly = true)
    public byte[] bestSellerCsv(LocalDate startDate, LocalDate endDate) {
        var rows = bestSellers(startDate, endDate);
        return csv(new String[]{"peringkat", "sku", "barang", "total_keluar", "satuan"}, rows.stream()
                .map(row -> new String[]{row.getSku(), row.getItemName(), row.getTotalQuantity().toPlainString(), row.getBaseUnit()}).toList(), true);
    }

    @Transactional(readOnly = true)
    public byte[] expiringCsv(int days) {
        var rows = expiringBatches(days);
        return csv(new String[]{"batch", "sku", "barang", "sisa_stok", "satuan", "tanggal_kadaluarsa", "status"}, rows.stream()
                .map(batch -> new String[]{batch.getBatchNumber(), batch.getItem().getSku(), batch.getItem().getName(),
                        batch.getRemainingQty().toPlainString(), batch.getItem().getBaseUnit(), String.valueOf(batch.getExpiredDate()),
                        batch.getExpiredDate().isBefore(LocalDate.now()) ? "EXPIRED" : "EXPIRING"}).toList(), false);
    }

    @Transactional(readOnly = true)
    public byte[] bestSellerPdf(LocalDate startDate, LocalDate endDate) {
        var rows = bestSellers(startDate, endDate);
        return pdf("Laporan Barang Terlaris", new String[]{"SKU", "Barang", "Total Keluar", "Satuan"}, rows.stream()
                .map(row -> new String[]{row.getSku(), row.getItemName(), row.getTotalQuantity().toPlainString(), row.getBaseUnit()}).toList());
    }

    @Transactional(readOnly = true)
    public byte[] expiringPdf(int days) {
        var rows = expiringBatches(days);
        return pdf("Laporan Batch Mendekati Kadaluarsa", new String[]{"Batch", "SKU", "Barang", "Sisa", "Expired", "Status"}, rows.stream()
                .map(batch -> new String[]{batch.getBatchNumber(), batch.getItem().getSku(), batch.getItem().getName(),
                        batch.getRemainingQty().toPlainString() + " " + batch.getItem().getBaseUnit(), String.valueOf(batch.getExpiredDate()),
                        batch.getExpiredDate().isBefore(LocalDate.now()) ? "EXPIRED" : "EXPIRING"}).toList());
    }

    private byte[] csv(String[] header, List<String[]> rows, boolean ranked) {
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
             CSVWriter writer = new CSVWriter(new OutputStreamWriter(bytes, StandardCharsets.UTF_8))) {
            writer.writeNext(header);
            for (int i = 0; i < rows.size(); i++) {
                String[] row = rows.get(i);
                String[] output = ranked ? new String[row.length + 1] : row.clone();
                if (ranked) {
                    output[0] = String.valueOf(i + 1);
                    System.arraycopy(row, 0, output, 1, row.length);
                }
                for (int col = 0; col < output.length; col++) output[col] = safeCsv(output[col]);
                writer.writeNext(output);
            }
            writer.flush(); return bytes.toByteArray();
        } catch (Exception exception) { throw new IllegalStateException("Gagal membuat CSV laporan", exception); }
    }

    private String safeCsv(String value) {
        if (value != null && !value.isEmpty() && "=+-@\t\r".indexOf(value.charAt(0)) >= 0) return "'" + value;
        return value == null ? "" : value;
    }

    private byte[] pdf(String title, String[] headings, List<String[]> rows) {
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            Document document = new Document(); PdfWriter.getInstance(document, bytes); document.open();
            document.add(new Paragraph(title)); document.add(new Paragraph("Dibuat: " + Instant.now()));
            PdfPTable table = new PdfPTable(headings.length);
            for (String heading : headings) table.addCell(heading);
            for (String[] row : rows) for (String cell : row) table.addCell(cell == null ? "" : cell);
            document.add(table); document.close(); return bytes.toByteArray();
        } catch (Exception exception) { throw new IllegalStateException("Gagal membuat PDF laporan", exception); }
    }

    @Transactional(readOnly = true)
    public byte[] stockMovementCsv() {
        List<StockMovement> rows = movements.findAllByOrderByCreatedAtDesc();
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
             CSVWriter writer = new CSVWriter(new OutputStreamWriter(bytes, StandardCharsets.UTF_8))) {
            writer.writeNext(new String[]{"id", "item", "batch", "type", "quantity", "reference", "created_at"});
            for (StockMovement row : rows) writer.writeNext(new String[]{
                    String.valueOf(row.getId()), row.getItem().getName(),
                    row.getBatch() == null ? "" : row.getBatch().getBatchNumber(), row.getType().name(),
                    row.getQuantity().toPlainString(), row.getReference() == null ? "" : row.getReference(), row.getCreatedAt().toString()
            });
            writer.flush();
            return bytes.toByteArray();
        } catch (Exception exception) {
            throw new IllegalStateException("Gagal membuat CSV mutasi stok", exception);
        }
    }

    @Transactional(readOnly = true)
    public byte[] stockMovementPdf() {
        List<StockMovement> rows = movements.findAllByOrderByCreatedAtDesc();
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            Document document = new Document();
            PdfWriter.getInstance(document, bytes);
            document.open();
            document.add(new Paragraph("Laporan Mutasi Stok"));
            document.add(new Paragraph("Dibuat: " + Instant.now()));
            PdfPTable table = new PdfPTable(new float[]{1, 3, 2, 2, 2, 3});
            for (String heading : new String[]{"ID", "Barang", "Batch", "Jenis", "Qty", "Waktu"}) table.addCell(heading);
            for (StockMovement row : rows) {
                table.addCell(String.valueOf(row.getId()));
                table.addCell(row.getItem().getName());
                table.addCell(row.getBatch() == null ? "-" : row.getBatch().getBatchNumber());
                table.addCell(row.getType().name());
                table.addCell(row.getQuantity().toPlainString());
                table.addCell(row.getCreatedAt().toString());
            }
            document.add(table);
            document.close();
            return bytes.toByteArray();
        } catch (Exception exception) {
            throw new IllegalStateException("Gagal membuat PDF mutasi stok", exception);
        }
    }
}
