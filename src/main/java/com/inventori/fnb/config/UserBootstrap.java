package com.inventori.fnb.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.inventori.fnb.entity.Role;
import com.inventori.fnb.repository.RoleRepository;
import com.inventori.fnb.repository.UserRepository;

@Configuration
public class UserBootstrap {
    private static final String[] DEFAULT_ROLES = {
            "ROLE_SUPER_ADMIN", "ROLE_HEAD_WAREHOUSE", "ROLE_PURCHASING", "ROLE_CASHIER", "ROLE_OPERATIONAL_MANAGER"
    };

    @Bean
    ApplicationRunner seedRolesAndSecureDemoUsers(RoleRepository roles, UserRepository users, PasswordEncoder encoder,
            @Value("${APP_PASSWORD_SUPERADMIN:Halo123}") String superAdminPassword,
            @Value("${APP_PASSWORD_WAREHOUSE:Halo123}") String warehousePassword,
            @Value("${APP_PASSWORD_PURCHASING:Halo123}") String purchasingPassword,
            @Value("${APP_PASSWORD_CASHIER:Halo123}") String cashierPassword,
            @Value("${APP_PASSWORD_MANAGER:Halo123}") String managerPassword) {
        return args -> {
            for (String roleName : DEFAULT_ROLES) {
                roles.findByName(roleName).orElseGet(() -> roles.save(new Role(roleName, roleName.substring(5))));
            }
            refreshExistingDemoPassword(users, encoder, "superadmin", superAdminPassword);
            refreshExistingDemoPassword(users, encoder, "warehouse", warehousePassword);
            refreshExistingDemoPassword(users, encoder, "purchasing", purchasingPassword);
            refreshExistingDemoPassword(users, encoder, "cashier", cashierPassword);
            refreshExistingDemoPassword(users, encoder, "manager", managerPassword);
        };
    }

    private void refreshExistingDemoPassword(UserRepository users, PasswordEncoder encoder,
                                             String username, String rawPassword) {
        users.findByUsername(username).ifPresent(user -> {
            user.updatePasswordHash(encoder.encode(rawPassword));
            users.save(user);
        });
    }

}
