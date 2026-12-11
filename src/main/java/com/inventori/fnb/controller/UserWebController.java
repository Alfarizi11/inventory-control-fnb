package com.inventori.fnb.controller;

import com.inventori.fnb.repository.RoleRepository;
import com.inventori.fnb.repository.PermissionRepository;
import com.inventori.fnb.repository.UserRepository;
import com.inventori.fnb.service.UserAdministrationService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Map;

@Controller
public class UserWebController {
    private final UserRepository users;
    private final RoleRepository roles;
    private final UserAdministrationService userAdministration;
    private final PermissionRepository permissions;

    public UserWebController(UserRepository users, RoleRepository roles, UserAdministrationService userAdministration, PermissionRepository permissions) {
        this.users = users;
        this.roles = roles;
        this.userAdministration = userAdministration;
        this.permissions = permissions;
    }

    @GetMapping("/users")
    public String users(Model model, Authentication authentication) {
        model.addAttribute("users", users.findAllByOrderByUsernameAsc());
        model.addAttribute("roles", roles.findAllByOrderByNameAsc());
        model.addAttribute("permissions", permissions.findAll());
        model.addAttribute("currentUsername", authentication.getName());
        return "users/list";
    }

    @PostMapping("/users/{id}/permissions")
    public String updatePermissions(@org.springframework.web.bind.annotation.PathVariable Long id,
                                    @RequestParam Map<String, String> form, RedirectAttributes flash) {
        try {
            Map<String, String> requested = new java.util.HashMap<>();
            form.forEach((key, value) -> {
                if (key.startsWith("permission_")) requested.put(key.substring("permission_".length()), value);
            });
            userAdministration.updatePermissionOverrides(id, requested);
            flash.addFlashAttribute("success", "Hak akses khusus pengguna berhasil disimpan.");
        } catch (IllegalArgumentException exception) {
            flash.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/users";
    }

    @PostMapping("/users")
    public String createUser(@RequestParam String username, @RequestParam String password,
                             @RequestParam Long roleId, RedirectAttributes flash) {
        try {
            var createdUser = userAdministration.createUser(username, password, roleId);
            flash.addFlashAttribute("success", "Pengguna " + createdUser.getUsername() + " berhasil ditambahkan dengan role yang dipilih.");
        } catch (IllegalArgumentException exception) {
            flash.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/users";
    }

    @PostMapping("/users/{id}/delete")
    public String deleteUser(@org.springframework.web.bind.annotation.PathVariable Long id,
                             Authentication authentication, RedirectAttributes flash) {
        try {
            userAdministration.deleteUser(id, authentication.getName());
            flash.addFlashAttribute("success", "Pengguna berhasil dinonaktifkan.");
        } catch (IllegalArgumentException exception) {
            flash.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/users";
    }
}
