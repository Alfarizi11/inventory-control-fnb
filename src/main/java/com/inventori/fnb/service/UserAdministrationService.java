package com.inventori.fnb.service;

import com.inventori.fnb.entity.Role;
import com.inventori.fnb.entity.User;
import com.inventori.fnb.entity.Permission;
import com.inventori.fnb.entity.UserPermission;
import com.inventori.fnb.repository.PermissionRepository;
import com.inventori.fnb.repository.RoleRepository;
import com.inventori.fnb.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.Map;
import java.util.HashSet;

@Service
public class UserAdministrationService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final PermissionRepository permissions;

    public UserAdministrationService(UserRepository users, RoleRepository roles, PasswordEncoder passwordEncoder, PermissionRepository permissions) {
        this.users = users;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.permissions = permissions;
    }

    @Transactional
    public User createUser(String usernameInput, String rawPassword, Long roleId) {
        if (usernameInput == null || usernameInput.isBlank()) {
            throw new IllegalArgumentException("Nama pengguna wajib diisi.");
        }
        String username = usernameInput.trim().toLowerCase(Locale.ROOT);
        if (username.length() < 3 || username.length() > 80 || !username.matches("[a-z0-9._-]+")) {
            throw new IllegalArgumentException("Nama pengguna harus 3–80 karakter dan hanya boleh berisi huruf, angka, titik, garis bawah, atau tanda hubung.");
        }
        if (users.existsByUsername(username)) {
            throw new IllegalArgumentException("Nama pengguna tersebut sudah terdaftar.");
        }
        if (rawPassword == null || rawPassword.length() < 8 || rawPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password harus minimal 8 karakter dan maksimal 72 byte.");
        }
        if (roleId == null) {
            throw new IllegalArgumentException("Pilih role untuk pengguna.");
        }
        Role role = roles.findById(roleId)
                .orElseThrow(() -> new IllegalArgumentException("Role yang dipilih tidak ditemukan."));
        try {
            return users.saveAndFlush(new User(username, passwordEncoder.encode(rawPassword), Set.of(role)));
        } catch (DataIntegrityViolationException exception) {
            throw new IllegalArgumentException("Nama pengguna tersebut sudah terdaftar.", exception);
        }
    }

    @Transactional
    public void deleteUser(Long userId, String currentUsername) {
        User user = users.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Pengguna tidak ditemukan."));
        if (user.getUsername().equals(currentUsername)) {
            throw new IllegalArgumentException("Akun yang sedang digunakan tidak dapat dihapus.");
        }
        boolean isOwner = user.getRoles().stream()
                .anyMatch(role -> role.getName().equals("ROLE_SYSTEM_OWNER"));
        if (isOwner && users.countByRoleName("ROLE_SYSTEM_OWNER") <= 1) {
            throw new IllegalArgumentException("Akun System Owner terakhir tidak dapat dinonaktifkan.");
        }
        user.disable();
        users.save(user);
    }

    @Transactional
    public void updatePermissionOverrides(Long userId, Map<String, String> requested) {
        User user = users.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Pengguna tidak ditemukan."));
        Set<UserPermission> overrides = new HashSet<>();
        if (requested != null) requested.forEach((code, value) -> {
            if (value == null || value.isBlank() || value.equals("INHERIT")) return;
            Permission permission = permissions.findByCode(code)
                    .orElseThrow(() -> new IllegalArgumentException("Permission tidak ditemukan: " + code));
            UserPermission.Decision decision;
            try { decision = UserPermission.Decision.valueOf(value); }
            catch (IllegalArgumentException exception) { throw new IllegalArgumentException("Nilai izin tidak valid."); }
            overrides.add(new UserPermission(permission, decision));
        });
        user.replacePermissionOverrides(overrides);
        users.save(user);
    }
}
