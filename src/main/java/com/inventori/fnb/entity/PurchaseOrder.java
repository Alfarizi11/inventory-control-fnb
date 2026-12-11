package com.inventori.fnb.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "purchase_orders")
public class PurchaseOrder {
    public enum Status { DRAFT, ORDERED, PARTIALLY_RECEIVED, RECEIVED, CANCELLED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "order_number", nullable = false, unique = true, length = 40)
    private String orderNumber;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private Status status = Status.ORDERED;
    @Column(length = 255)
    private String notes;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "purchase_order_id", nullable = false)
    private List<PurchaseOrderLine> lines = new ArrayList<>();

    protected PurchaseOrder() {}
    public PurchaseOrder(String orderNumber, Supplier supplier, User createdBy, String notes) {
        this.orderNumber = orderNumber;
        this.supplier = supplier;
        this.createdBy = createdBy;
        this.notes = notes;
    }
    public void addLine(PurchaseOrderLine line) { lines.add(line); }
    public Long getId() { return id; }
    public String getOrderNumber() { return orderNumber; }
    public Supplier getSupplier() { return supplier; }
    public Status getStatus() { return status; }
    public String getNotes() { return notes; }
    public User getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public List<PurchaseOrderLine> getLines() { return List.copyOf(lines); }
}
