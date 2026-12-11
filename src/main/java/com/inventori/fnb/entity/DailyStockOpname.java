package com.inventori.fnb.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "app_stock_opname_harian", uniqueConstraints = @UniqueConstraint(name = "uq_app_stock_opname_harian", columnNames = {"tanggal", "bahan_id"}))
public class DailyStockOpname {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "opname_id")
    private Long id;
    @Column(nullable = false)
    private LocalDate tanggal;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "bahan_id", nullable = false)
    private Item item;
    @Column(name = "beginning_stock", nullable = false, precision = 14, scale = 4)
    private BigDecimal beginningStock = BigDecimal.ZERO;
    @Column(name = "stock_in", nullable = false, precision = 14, scale = 4)
    private BigDecimal stockIn = BigDecimal.ZERO;
    @Column(name = "sold_atau_out", nullable = false, precision = 14, scale = 4)
    private BigDecimal soldOrOut = BigDecimal.ZERO;
    @Column(name = "mutasi_net", nullable = false, precision = 14, scale = 4)
    private BigDecimal mutationNet = BigDecimal.ZERO;
    @Column(name = "system_stock", nullable = false, precision = 14, scale = 4)
    private BigDecimal systemStock = BigDecimal.ZERO;
    @Column(name = "actual_stock", precision = 14, scale = 4)
    private BigDecimal actualStock;
    @Column(name = "variance_qty", precision = 14, scale = 4)
    private BigDecimal variance;
    @Column(name = "catatan_selisih", length = 255)
    private String differenceNote;
    @Column(name = "is_counted", nullable = false)
    private boolean counted;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "counted_by")
    private User countedBy;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected DailyStockOpname() {}
    public DailyStockOpname(LocalDate tanggal, Item item) { this.tanggal = tanggal; this.item = item; }
    public void recalculate(BigDecimal beginning, BigDecimal stockIn, BigDecimal soldOrOut, BigDecimal mutationNet) {
        this.beginningStock = beginning;
        this.stockIn = stockIn;
        this.soldOrOut = soldOrOut;
        this.mutationNet = mutationNet;
        this.systemStock = beginning.add(stockIn).subtract(soldOrOut).add(mutationNet);
        this.variance = counted ? actualStock.subtract(systemStock) : null;
        this.updatedAt = Instant.now();
    }
    public void recordCount(BigDecimal actual, String note, User actor) {
        this.actualStock = actual;
        this.counted = true;
        this.variance = actual.subtract(systemStock);
        this.differenceNote = note == null || note.isBlank() ? null : note.trim();
        this.countedBy = actor;
        this.updatedAt = Instant.now();
    }
    public Long getId() { return id; }
    public LocalDate getTanggal() { return tanggal; }
    public Item getItem() { return item; }
    public BigDecimal getBeginningStock() { return beginningStock; }
    public BigDecimal getStockIn() { return stockIn; }
    public BigDecimal getSoldOrOut() { return soldOrOut; }
    public BigDecimal getMutationNet() { return mutationNet; }
    public BigDecimal getSystemStock() { return systemStock; }
    public BigDecimal getActualStock() { return actualStock; }
    public BigDecimal getVariance() { return variance; }
    public String getDifferenceNote() { return differenceNote; }
    public boolean isCounted() { return counted; }
    public User getCountedBy() { return countedBy; }
    public Instant getUpdatedAt() { return updatedAt; }
}
