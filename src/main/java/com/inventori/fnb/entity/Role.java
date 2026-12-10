package com.inventori.fnb.entity;

import jakarta.persistence.*;
import org.springframework.security.core.GrantedAuthority;

@Entity
@Table(name = "roles")
public class Role implements GrantedAuthority {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "role_name", nullable = false, unique = true, length = 40)
    private String name;
    @Column(length = 160)
    private String description;

    protected Role() {}
    public Role(String name, String description) { this.name = name; this.description = description; }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    @Override public String getAuthority() { return name.startsWith("ROLE_") ? name : "ROLE_" + name; }
}
