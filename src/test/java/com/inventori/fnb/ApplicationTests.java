package com.inventori.fnb;

import com.inventori.fnb.repository.RoleRepository;
import com.inventori.fnb.repository.UserRepository;
import com.inventori.fnb.service.UserAdministrationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ApplicationTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserAdministrationService userAdministration;

    @Test
    void contextLoads() {
    }

    @Test
    void cashierPageIsAvailableToSuperAdmin() throws Exception {
        mockMvc.perform(get("/cashier").with(user("superadmin").roles("SUPER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Kasir")));
    }

    @Test
    void cashierPageIsAvailableToOperationalManager() throws Exception {
        mockMvc.perform(get("/cashier").with(user("manager").roles("OPERATIONAL_MANAGER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Kasir")));
    }

    @Test
    void cashierPageIsAvailableToCashier() throws Exception {
        mockMvc.perform(get("/cashier").with(user("cashier").roles("CASHIER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Menu tersedia")));

        mockMvc.perform(get("/dashboard").with(user("cashier").roles("CASHIER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dashboard · Kasir")))
                .andExpect(content().string(containsString("Buka Kasir")));
    }

    @Test
    void cashierPageRemainsRestrictedFromWarehouseRole() throws Exception {
        mockMvc.perform(get("/cashier").with(user("warehouse").roles("HEAD_WAREHOUSE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void superAdminCanViewRegisteredUsersAndRoles() throws Exception {
        mockMvc.perform(get("/users").with(user("superadmin").roles("SUPER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pengguna terdaftar")))
                .andExpect(content().string(containsString("superadmin")))
                .andExpect(content().string(containsString("Manajer Operasional")));
    }

    @Test
    void nonAdminCannotViewUserManagement() throws Exception {
        mockMvc.perform(get("/users").with(user("cashier").roles("CASHIER")))
                .andExpect(status().isForbidden());
    }

    @Test
    @Transactional
    void superAdminCanCreateUserAndAssignManagerRole() throws Exception {
        String username = "test-rifki-" + java.util.UUID.randomUUID().toString().substring(0, 8);
        Long managerRoleId = roleRepository.findByName("ROLE_OPERATIONAL_MANAGER").orElseThrow().getId();

        mockMvc.perform(post("/users")
                        .with(user("superadmin").roles("SUPER_ADMIN"))
                        .with(csrf())
                        .param("username", username)
                        .param("password", "Secure123")
                        .param("roleId", managerRoleId.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/users"));

        var createdUser = userRepository.findByUsername(username).orElseThrow();
        assertTrue(createdUser.getRoles().stream().anyMatch(role -> role.getName().equals("ROLE_OPERATIONAL_MANAGER")));
        assertNotEquals("Secure123", createdUser.getPassword());
    }

    @Test
    @Transactional
    void superAdminCanDeleteAnotherUser() throws Exception {
        Long managerRoleId = roleRepository.findByName("ROLE_OPERATIONAL_MANAGER").orElseThrow().getId();
        String username = "test-delete-" + java.util.UUID.randomUUID().toString().substring(0, 8);
        var createdUser = userAdministration.createUser(username, "Secure123", managerRoleId);

        mockMvc.perform(post("/users/{id}/delete", createdUser.getId())
                        .with(user("superadmin").roles("SUPER_ADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/users"));

        assertFalse(userRepository.findByUsername(username).isPresent());
    }
}
