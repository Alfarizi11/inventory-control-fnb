package com.inventori.fnb.config;

import com.inventori.fnb.repository.UserRepository;
import org.springframework.http.HttpMethod;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
        return http
                .csrf(org.springframework.security.config.Customizer.withDefaults())
                .sessionManagement(session -> session.sessionFixation(fixation -> fixation.migrateSession()))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login", "/css/**", "/error", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/", "/dashboard").hasAuthority("PERM_DASHBOARD_READ")
                        .requestMatchers("/users/**").hasAuthority("PERM_USER_MANAGE")
                        .requestMatchers("/purchase-orders/**").hasAuthority("PERM_PURCHASE_ORDER_MANAGE")
                        .requestMatchers("/settings/**").hasAuthority("PERM_SYSTEM_CONFIG")
                        .requestMatchers("/backups/**").hasAuthority("PERM_BACKUP_RESTORE")
                        .requestMatchers("/alerts/**").hasAuthority("PERM_ALERT_MANAGE")
                        .requestMatchers("/goods-in/**").hasAuthority("PERM_STOCK_IN")
                        .requestMatchers(HttpMethod.GET, "/suppliers/**").hasAuthority("PERM_SUPPLIER_READ")
                        .requestMatchers(HttpMethod.POST, "/suppliers/**").hasAuthority("PERM_SUPPLIER_MANAGE")
                        .requestMatchers(HttpMethod.GET, "/items/new", "/packages/*/edit").hasAuthority("PERM_PRODUCT_MANAGE")
                        .requestMatchers(HttpMethod.GET, "/items/**", "/packages/**").hasAuthority("PERM_PRODUCT_READ")
                        .requestMatchers(HttpMethod.POST, "/items/**", "/packages/**").hasAuthority("PERM_PRODUCT_MANAGE")
                        .requestMatchers("/goods-out/**", "/cashier/orders/**", "/pos/**").hasAuthority("PERM_STOCK_OUT")
                        .requestMatchers("/cashier").hasAuthority("PERM_STOCK_OUT")
                        .requestMatchers("/adjustments/**").hasAuthority("PERM_STOCK_OPNAME_MANAGE")
                        .requestMatchers(HttpMethod.GET, "/stock-movements").hasAuthority("PERM_STOCK_HISTORY_READ")
                        .requestMatchers(HttpMethod.GET, "/reports/opname").hasAuthority("PERM_STOCK_OPNAME_REPORT")
                        .requestMatchers("/reports/**").hasAuthority("PERM_REPORT_READ")
                        .requestMatchers(HttpMethod.GET, "/api/v1/items", "/api/v1/items/*", "/api/v1/packages").hasAuthority("PERM_PRODUCT_READ")
                        .requestMatchers(HttpMethod.POST, "/api/v1/items").hasAuthority("PERM_PRODUCT_MANAGE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/items/*/receipts").hasAuthority("PERM_STOCK_IN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/items/*/issues", "/api/v1/packages/*/produce", "/api/v1/pos/orders/*").hasAuthority("PERM_STOCK_OUT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/items/*/adjustments").hasAuthority("PERM_STOCK_OPNAME_MANAGE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/stock-movements").hasAuthority("PERM_STOCK_HISTORY_READ")
                        .requestMatchers(HttpMethod.POST, "/api/v1/packages").hasAuthority("PERM_PRODUCT_MANAGE")
                        .requestMatchers("/api/v1/reports/**").hasAuthority("PERM_REPORT_READ")
                        .requestMatchers(HttpMethod.GET, "/api/items", "/api/packages").hasAuthority("PERM_PRODUCT_READ")
                        .requestMatchers(HttpMethod.POST, "/api/items").hasAuthority("PERM_PRODUCT_MANAGE")
                        .requestMatchers(HttpMethod.POST, "/api/items/*/receipts").hasAuthority("PERM_STOCK_IN")
                        .requestMatchers(HttpMethod.POST, "/api/items/*/issues", "/api/packages/*/produce").hasAuthority("PERM_STOCK_OUT")
                        .requestMatchers(HttpMethod.POST, "/api/items/*/adjustments").hasAuthority("PERM_STOCK_OPNAME_MANAGE")
                        .requestMatchers(HttpMethod.GET, "/api/stock-movements").hasAuthority("PERM_STOCK_HISTORY_READ")
                        .requestMatchers(HttpMethod.POST, "/api/packages").hasAuthority("PERM_PRODUCT_MANAGE")
                        .requestMatchers("/api/**").denyAll()
                        .anyRequest().authenticated())
                .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/dashboard", true).permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?logout").permitAll())
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    UserDetailsService userDetailsService(UserRepository users) {
        return username -> users.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Pengguna tidak ditemukan"));
    }
}
