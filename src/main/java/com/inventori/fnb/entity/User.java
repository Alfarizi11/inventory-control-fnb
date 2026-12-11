package com.inventori.fnb.entity;

import jakarta.persistence.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
public class User implements UserDetails {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 80)
    private String username;
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;
    @Column(nullable = false)
    private boolean enabled = true;
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"), inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<Role> roles = new HashSet<>();
    @OneToMany(fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "user_id", nullable = false)
    private Set<UserPermission> permissionOverrides = new HashSet<>();

    protected User() {}
    public User(String username, String passwordHash, Set<Role> roles) {
        this.username = username; this.passwordHash = passwordHash; this.roles = new HashSet<>(roles);
    }
    public Long getId() { return id; }
    @Override public String getUsername() { return username; }
    @Override public String getPassword() { return passwordHash; }
    public Set<Role> getRoles() { return Set.copyOf(roles); }
    public void updatePasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    @Override public Collection<? extends GrantedAuthority> getAuthorities() {
        Set<String> authorities = new HashSet<>();
        roles.forEach(role -> {
            authorities.add(role.getAuthority());
            role.getPermissions().forEach(permission -> authorities.add(permission.getAuthority()));
        });
        Set<String> denied = new HashSet<>();
        permissionOverrides.forEach(override -> {
            String authority = override.getPermission().getAuthority();
            if (override.getDecision() == UserPermission.Decision.DENY) denied.add(authority);
            else authorities.add(authority);
        });
        authorities.removeAll(denied);
        return authorities.stream().<GrantedAuthority>map(SimpleGrantedAuthority::new).toList();
    }
    public Set<UserPermission> getPermissionOverrides() { return Set.copyOf(permissionOverrides); }
    public String getPermissionOverrideDecision(String permissionCode) {
        return permissionOverrides.stream()
                .filter(override -> override.getPermission().getCode().equals(permissionCode))
                .map(override -> override.getDecision().name()).findFirst().orElse("INHERIT");
    }
    public void replacePermissionOverrides(Set<UserPermission> overrides) {
        permissionOverrides.clear();
        permissionOverrides.addAll(overrides);
    }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return enabled; }
    public void disable() { this.enabled = false; }
}
