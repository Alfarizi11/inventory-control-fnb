package com.inventori.fnb.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "alert_notifications", indexes = @Index(name = "idx_alert_active", columnList = "active, kind"))
public class AlertNotification {
    public enum Kind { LOW_STOCK, EXPIRING, EXPIRED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "alert_key", nullable = false, unique = true, length = 180)
    private String alertKey;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private Kind kind;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id")
    private Item item;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id")
    private ItemBatch batch;
    @Column(nullable = false, length = 300)
    private String message;
    @Column(nullable = false)
    private boolean active = true;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "resolved_at")
    private Instant resolvedAt;

    protected AlertNotification() {}
    public AlertNotification(String alertKey, Kind kind, Item item, ItemBatch batch, String message) {
        this.alertKey = alertKey; this.kind = kind; this.item = item; this.batch = batch; this.message = message;
    }
    public Long getId() { return id; }
    public String getAlertKey() { return alertKey; }
    public Kind getKind() { return kind; }
    public Item getItem() { return item; }
    public ItemBatch getBatch() { return batch; }
    public String getMessage() { return message; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public void resolve() { this.active = false; this.resolvedAt = Instant.now(); }
}
