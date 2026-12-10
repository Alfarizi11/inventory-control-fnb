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
                        .requestMatchers("/", "/dashboard").hasAnyRole("SUPER_ADMIN", "OPERATIONAL_MANAGER", "HEAD_WAREHOUSE", "PURCHASING", "CASHIER")
                        .requestMatchers("/users/**").hasRole("SUPER_ADMIN")
                        .requestMatchers("/alerts/**").hasAnyRole("SUPER_ADMIN", "HEAD_WAREHOUSE", "OPERATIONAL_MANAGER")
                        .requestMatchers("/goods-in/**", "/suppliers/**").hasAnyRole("SUPER_ADMIN", "OPERATIONAL_MANAGER", "HEAD_WAREHOUSE", "PURCHASING")
                        .requestMatchers("/packages/**").hasAnyRole("SUPER_ADMIN", "HEAD_WAREHOUSE", "OPERATIONAL_MANAGER")
                        .requestMatchers("/cashier", "/cashier/**", "/pos/**").hasAnyRole("SUPER_ADMIN", "OPERATIONAL_MANAGER", "CASHIER")
                        .requestMatchers("/goods-out/**").hasAnyRole("SUPER_ADMIN", "HEAD_WAREHOUSE", "OPERATIONAL_MANAGER")
                        .requestMatchers("/adjustments/**").hasAnyRole("SUPER_ADMIN", "HEAD_WAREHOUSE", "OPERATIONAL_MANAGER")
                        .requestMatchers("/reports/**").hasAnyRole("SUPER_ADMIN", "OPERATIONAL_MANAGER", "HEAD_WAREHOUSE", "PURCHASING")
                        .requestMatchers(HttpMethod.POST, "/items/*/deactivate").hasAnyRole("SUPER_ADMIN", "OPERATIONAL_MANAGER")
                        .requestMatchers("/items/**").hasAnyRole("SUPER_ADMIN", "OPERATIONAL_MANAGER", "HEAD_WAREHOUSE", "PURCHASING")
                        .requestMatchers("/api/v1/pos/**").hasAnyRole("SUPER_ADMIN", "OPERATIONAL_MANAGER", "CASHIER")
                        .requestMatchers("/api/v1/**").hasAnyRole("SUPER_ADMIN", "OPERATIONAL_MANAGER", "HEAD_WAREHOUSE", "PURCHASING")
                        .requestMatchers("/api/**").hasAnyRole("SUPER_ADMIN", "OPERATIONAL_MANAGER", "HEAD_WAREHOUSE", "PURCHASING")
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
