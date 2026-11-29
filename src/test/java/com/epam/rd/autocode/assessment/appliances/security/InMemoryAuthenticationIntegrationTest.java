package com.epam.rd.autocode.assessment.appliances.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles({"dev", "auth-memory"})
@TestPropertySource(properties = {
        "app.auth.memory.client.email=mercury@gmail.com",
        "app.auth.memory.client.password=MemoryClient!123",
        "app.auth.memory.employee.email=phobos@gmail.com",
        "app.auth.memory.employee.password=MemoryEmployee!123"
})
class InMemoryAuthenticationIntegrationTest {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void authenticatesConfiguredClientAndKeepsItsClientRole() {
        Authentication authentication = authenticate("MERCURY@GMAIL.COM", "MemoryClient!123");

        assertThat(authentication.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_CLIENT");
        assertThat(authentication.getPrincipal()).isInstanceOf(AppUserDetails.class);
        assertThat(((AppUserDetails) authentication.getPrincipal()).getId()).isNotNull();
    }

    @Test
    void authenticatesConfiguredEmployeeAndKeepsItsEmployeeRole() {
        Authentication authentication = authenticate("phobos@gmail.com", "MemoryEmployee!123");

        assertThat(authentication.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_EMPLOYEE");
    }

    @Test
    void inMemoryPasswordIsEncodedAndDatabaseOnlyUsersCannotLogInThroughThisMode() {
        UserDetails client = userDetailsService.loadUserByUsername("mercury@gmail.com");
        assertThat(passwordEncoder.matches("MemoryClient!123", client.getPassword())).isTrue();

        assertThatThrownBy(() -> authenticate("venus@gmail.com", "any-password"))
                .isInstanceOf(BadCredentialsException.class);
    }

    private Authentication authenticate(String username, String password) {
        return authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(username, password));
    }
}
