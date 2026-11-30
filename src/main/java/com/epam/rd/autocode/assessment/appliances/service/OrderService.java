package com.epam.rd.autocode.assessment.appliances.service;

import com.epam.rd.autocode.assessment.appliances.dto.OrderDto;
import com.epam.rd.autocode.assessment.appliances.dto.filter.OrderFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.prepost.PostAuthorize;
import org.springframework.security.core.parameters.P;

/**
 * Orders. Access (checked by Spring Security method security, in addition to the URL rules and the controller):
 *
 * <ul>
 *   <li>employees may do everything, but approve only under their own email;</li>
 *   <li>a client may list, open, create, change and delete only THEIR OWN orders, and can never approve.</li>
 * </ul>
 *
 * Ownership is decided by the order's client ({@code returnObject.clientId == principal.id}) or by the custom
 * expression bean {@code @orderSecurity.isOwner(id, email)}. A denied call throws AccessDeniedException.
 */
public interface OrderService {

    /** All orders (employee view). */
    @PreAuthorize("hasRole('EMPLOYEE')")
    Page<OrderDto> findAll(Pageable pageable);

    /** The orders of one client, identified by the login name (email). */
    @PreAuthorize("hasRole('EMPLOYEE') or (hasRole('CLIENT') and #email == authentication.name)")
    Page<OrderDto> findByClientEmail(@P("email") String email, Pageable pageable);

    /** One order with its rows. */
    @PreAuthorize("hasAnyRole('CLIENT', 'EMPLOYEE')")
    @PostAuthorize("hasRole('EMPLOYEE') or (hasRole('CLIENT') and returnObject.clientId == principal.id)")
    OrderDto findById(Long id);

    /**
     * Creates an order for dto.getClientId(). Row amounts are calculated from the current appliance
     * prices; rows with the same appliance are merged.
     *
     * @throws com.epam.rd.autocode.assessment.appliances.exception.EmptyOrderException if there are no rows
     */
    @PreAuthorize("hasRole('EMPLOYEE') or (hasRole('CLIENT') and #dto.clientId == principal.id)")
    OrderDto create(@P("dto") OrderDto dto);

    /**
     * Replaces the rows of a not-yet-approved order.
     *
     * @throws com.epam.rd.autocode.assessment.appliances.exception.OrderAlreadyApprovedException if the order is already approved
     */
    @PreAuthorize("hasRole('EMPLOYEE') or (hasRole('CLIENT') and @orderSecurity.isOwner(#id, authentication.name))")
    OrderDto update(@P("id") Long id, OrderDto dto);

    /**
     * Approves the order on behalf of the employee with the given login email.
     *
     * @throws com.epam.rd.autocode.assessment.appliances.exception.OrderAlreadyApprovedException if it is already approved
     */
    @PreAuthorize("hasRole('EMPLOYEE') and #employeeEmail == authentication.name")
    OrderDto approve(Long orderId, @P("employeeEmail") String employeeEmail);

    /** Cancels an approved order without deleting its history. */
    @PreAuthorize("hasRole('EMPLOYEE') or (hasRole('CLIENT') and @orderSecurity.isOwner(#id, authentication.name))")
    OrderDto cancel(@P("id") Long id);

    /** @throws com.epam.rd.autocode.assessment.appliances.exception.OrderAlreadyApprovedException if the order is approved */
    @PreAuthorize("hasRole('EMPLOYEE') or (hasRole('CLIENT') and @orderSecurity.isOwner(#id, authentication.name))")
    void delete(@P("id") Long id);

    /** True if the order belongs to the client with this email (for @PreAuthorize checks). */
    @PreAuthorize("isAuthenticated()")
    boolean isOwner(Long orderId, String clientEmail);

    @PreAuthorize("hasRole('EMPLOYEE')")
    Page<OrderDto> findAll(OrderFilter filter, Pageable pageable);

    @PreAuthorize("hasRole('EMPLOYEE') or (hasRole('CLIENT') and #email == authentication.name)")
    Page<OrderDto> findByClientEmail(@P("email") String email, OrderFilter filter, Pageable pageable);
}
