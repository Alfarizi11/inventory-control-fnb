package com.inventori.fnb.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "stock_movements")
public class StockMovement {
    public enum Type { IN, OUT_MANUAL, OUT_PACKAGE_ORDER, ADJUSTMENT }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id")
    private ItemBatch batch;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    private Type type;
    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal quantity;
    @Column(name = "reference_note", length = 200)
    private String reference;
    @Column(name = "reason", length = 40)
    private String reason;
    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected StockMovement() {}
    public StockMovement(Item item, ItemBatch batch, Type type, BigDecimal quantity, String reference, String reason) {
        this.item = item; this.batch = batch; this.type = type; this.quantity = quantity; this.reference = reference; this.reason = reason;
    }
    public Long getId() { return id; }
    public Item getItem() { return item; }
    public ItemBatch getBatch() { return batch; }
    public Type getType() { return type; }
    public BigDecimal getQuantity() { return quantity; }
    public String getReference() { return reference; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }
}
