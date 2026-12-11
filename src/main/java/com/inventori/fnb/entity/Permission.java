package com.inventori.fnb.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "permissions")
public class Permission {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "permission_code", nullable = false, unique = true, length = 60)
    private String code;
    @Column(nullable = false, length = 160)
    private String description;

    protected Permission() {}
    public Permission(String code, String description) { this.code = code; this.description = description; }
    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getDescription() { return description; }
    public String getAuthority() { return "PERM_" + code; }
}
