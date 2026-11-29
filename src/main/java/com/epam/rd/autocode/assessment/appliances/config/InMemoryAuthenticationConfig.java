package com.epam.rd.autocode.assessment.appliances.config;

import com.epam.rd.autocode.assessment.appliances.model.Client;
import com.epam.rd.autocode.assessment.appliances.model.Employee;
import com.epam.rd.autocode.assessment.appliances.model.User;
import com.epam.rd.autocode.assessment.appliances.repository.ClientRepository;
import com.epam.rd.autocode.assessment.appliances.repository.EmployeeRepository;
import com.epam.rd.autocode.assessment.appliances.security.AppUserDetails;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Locale;

/**
 * Ephemeral credentials for local development and demos. Domain profiles still come from the database,
 * so the configured email addresses must identify existing client and employee records.
 */
@Slf4j
@Configuration
@Profile("auth-memory")
public class InMemoryAuthenticationConfig {

    @Bean
    public UserDetailsService inMemoryUserDetailsService(
            ClientRepository clientRepository,
            EmployeeRepository employeeRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.auth.memory.client.email}") String clientEmail,
            @Value("${app.auth.memory.client.password}") String clientPassword,
            @Value("${app.auth.memory.employee.email}") String employeeEmail,
            @Value("${app.auth.memory.employee.password}") String employeePassword) {

        String normalizedClientEmail = clientEmail.trim().toLowerCase(Locale.ROOT);
        String normalizedEmployeeEmail = employeeEmail.trim().toLowerCase(Locale.ROOT);
        if (normalizedClientEmail.equalsIgnoreCase(normalizedEmployeeEmail)) {
            throw new IllegalStateException("In-memory client and employee emails must be different");
        }

        InMemoryUserDetailsManager accounts = new InMemoryUserDetailsManager(
                org.springframework.security.core.userdetails.User.withUsername(normalizedClientEmail)
                        .password(passwordEncoder.encode(clientPassword)).roles("CLIENT").build(),
                org.springframework.security.core.userdetails.User.withUsername(normalizedEmployeeEmail)
                        .password(passwordEncoder.encode(employeePassword)).roles("EMPLOYEE").build());
        log.warn("SECURITY: in-memory authentication is active; credentials are ephemeral");
        return username -> {
            String normalizedUsername = username.trim().toLowerCase(Locale.ROOT);
            UserDetails memoryAccount = accounts.loadUserByUsername(normalizedUsername);
            String role = memoryAccount.getAuthorities().stream()
                    .map(authority -> authority.getAuthority())
                    .filter(authority -> authority.startsWith("ROLE_"))
                    .map(authority -> authority.substring("ROLE_".length()))
                    .findFirst()
                    .orElseThrow(() -> new UsernameNotFoundException("In-memory account has no role"));

            User profile = switch (role) {
                case "CLIENT" -> clientRepository.findByEmailIgnoreCase(normalizedUsername)
                        .map(client -> (User) client).orElse(null);
                case "EMPLOYEE" -> employeeRepository.findByEmailIgnoreCase(normalizedUsername)
                        .map(employee -> (User) employee).orElse(null);
                default -> null;
            };
            if (profile == null) {
                throw new UsernameNotFoundException(
                        "In-memory account must have a matching domain profile: " + username);
            }
            return new AppUserDetails(profile.getId(), profile.getName(), profile.getEmail(),
                    memoryAccount.getPassword(), role);
        };
    }
}
