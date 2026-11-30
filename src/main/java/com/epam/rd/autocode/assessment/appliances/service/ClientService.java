package com.epam.rd.autocode.assessment.appliances.service;

import com.epam.rd.autocode.assessment.appliances.dto.ClientDto;
import com.epam.rd.autocode.assessment.appliances.dto.filter.ClientFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;

/**
 * Clients. Access (checked by Spring Security method security, in addition to the URL rules):
 * employees only, except that a client may look up their own record by their own email, and that an anonymous
 * visitor may register themselves (see {@link #register(ClientDto)}).
 */
public interface ClientService {

    /** Paged, sorted search by name or email; empty query returns everything. */
    @PreAuthorize("hasRole('EMPLOYEE')")
    Page<ClientDto> search(String query, Pageable pageable);

    /** All clients sorted by name (for dropdowns). */
    @PreAuthorize("hasRole('EMPLOYEE')")
    List<ClientDto> findAll();

    @PreAuthorize("hasRole('EMPLOYEE')")
    ClientDto findById(Long id);

    /** For the logged-in client (the login name is the email). */
    @PreAuthorize("hasRole('EMPLOYEE') or #email == authentication.name")
    ClientDto findByEmail(@P("email") String email);

    /**
     * Self-registration of a visitor who is not logged in. It always creates a CLIENT (never an employee) and stores the
     * password as a BCrypt hash. Employees who add a client use {@link #create(ClientDto)} instead.
     */
    @PreAuthorize("isAnonymous()")
    ClientDto register(ClientDto dto);

    /** Creates the client; the password is stored as a BCrypt hash. */
    @PreAuthorize("hasRole('EMPLOYEE')")
    ClientDto create(ClientDto dto);

    /** Updates the client; an empty password keeps the current one. */
    @PreAuthorize("hasRole('EMPLOYEE')")
    ClientDto update(Long id, ClientDto dto);

    /** @throws com.epam.rd.autocode.assessment.appliances.exception.ResourceInUseException if the client has orders */
    @PreAuthorize("hasRole('EMPLOYEE')")
    void delete(Long id);

    /** Toggles the client's blocked state and returns the new state (true = blocked, false = unblocked). */
    @PreAuthorize("hasRole('EMPLOYEE')")
    boolean toggleBlocked(Long id);

    @PreAuthorize("hasRole('EMPLOYEE')")
    Page<ClientDto> filter(ClientFilter filter, Pageable pageable);
}
