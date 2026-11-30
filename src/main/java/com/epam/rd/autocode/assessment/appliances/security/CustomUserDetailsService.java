package com.epam.rd.autocode.assessment.appliances.security;

import com.epam.rd.autocode.assessment.appliances.model.Client;
import com.epam.rd.autocode.assessment.appliances.model.User;
import com.epam.rd.autocode.assessment.appliances.repository.BlockedClientRepository;
import com.epam.rd.autocode.assessment.appliances.repository.ClientRepository;
import com.epam.rd.autocode.assessment.appliances.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final ClientRepository clientRepository;
    private final EmployeeRepository employeeRepository;
    private final BlockedClientRepository blockedClientRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        if (username == null || username.isBlank()) {
            throw new UsernameNotFoundException("Login name is empty");
        }
        String email = username.trim();

        return clientRepository.findByEmailIgnoreCase(email)
                .map(this::toClientDetails)
                .or(() -> employeeRepository.findByEmailIgnoreCase(email).map(this::toEmployeeDetails))
                .orElseThrow(() -> {
                    log.debug("Login lookup found no user");
                    return new UsernameNotFoundException("User not found");
                });
    }

    private UserDetails toClientDetails(Client client) {
        boolean blocked = blockedClientRepository.existsById(client.getId());
        return new AppUserDetails(
                client.getId(), client.getName(), client.getEmail(), client.getPassword(), client.getRole(), blocked);
    }

    private UserDetails toEmployeeDetails(User employee) {
        return new AppUserDetails(
                employee.getId(), employee.getName(), employee.getEmail(), employee.getPassword(), employee.getRole(), false);
    }
}