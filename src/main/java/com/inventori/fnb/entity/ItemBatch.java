package com.inventori.fnb.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "item_batches", indexes = {
        @Index(name = "idx_item_batches_fefo", columnList = "item_id, expired_date, id")
})
public class ItemBatch {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @Column(name = "batch_number", nullable = false, length = 80)
    private String batchNumber;

    @Column(name = "initial_qty", nullable = false, precision = 14, scale = 3)
    private BigDecimal initialQty;

    @Column(name = "remaining_qty", nullable = false, precision = 14, scale = 3)
    private BigDecimal remainingQty;

    @Column(name = "purchase_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal purchasePrice;

    @Column(name = "expired_date")
    private LocalDate expiredDate;

    @Version
    @Column(nullable = false)
    private long version;

    protected ItemBatch() {}

    public ItemBatch(Item item, Supplier supplier, String batchNumber, BigDecimal initialQty,
                     BigDecimal purchasePrice, LocalDate expiredDate) {
        this.item = item;
        this.supplier = supplier;
        this.batchNumber = batchNumber;
        this.initialQty = initialQty;
        this.remainingQty = initialQty;
        this.purchasePrice = purchasePrice;
        this.expiredDate = expiredDate;
    }

    public Long getId() { return id; }
    public Item getItem() { return item; }
    public Supplier getSupplier() { return supplier; }
    public String getBatchNumber() { return batchNumber; }
    public BigDecimal getInitialQty() { return initialQty; }
    public BigDecimal getRemainingQty() { return remainingQty; }
    public BigDecimal getPurchasePrice() { return purchasePrice; }
    public LocalDate getExpiredDate() { return expiredDate; }
    public long getVersion() { return version; }

    public void deduct(BigDecimal quantity) {
        if (quantity == null || quantity.signum() <= 0 || remainingQty.compareTo(quantity) < 0) {
            throw new IllegalArgumentException("Pengurangan batch melebihi stok tersedia");
        }
        remainingQty = remainingQty.subtract(quantity);
    }

}
