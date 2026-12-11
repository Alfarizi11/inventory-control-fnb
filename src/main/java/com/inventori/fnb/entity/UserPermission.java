package com.inventori.fnb.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "user_permissions", uniqueConstraints = @UniqueConstraint(name = "uq_user_permission", columnNames = {"user_id", "permission_id"}))
public class UserPermission {
    public enum Decision { ALLOW, DENY }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "permission_id", nullable = false)
    private Permission permission;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private Decision decision;

    protected UserPermission() {}
    public UserPermission(Permission permission, Decision decision) { this.permission = permission; this.decision = decision; }
    public Permission getPermission() { return permission; }
    public Decision getDecision() { return decision; }
}
