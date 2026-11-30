package com.epam.rd.autocode.assessment.appliances.service;

import com.epam.rd.autocode.assessment.appliances.dto.ApplianceDto;
import com.epam.rd.autocode.assessment.appliances.dto.filter.ApplianceFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Appliances. Access (checked by Spring Security method security, in addition to the URL rules):
 * every logged-in user may look at appliances (clients need them to place orders);
 * only employees may create, change or delete them.
 */
public interface ApplianceService {

    /** Paged, sorted search by appliance name, model or manufacturer name; empty query returns everything. */
    @PreAuthorize("hasAnyRole('CLIENT', 'EMPLOYEE')")
    Page<ApplianceDto> search(String query, Pageable pageable);

    /** All appliances sorted by name (for dropdowns). */
    @PreAuthorize("hasAnyRole('CLIENT', 'EMPLOYEE')")
    List<ApplianceDto> findAll();

    @PreAuthorize("hasAnyRole('CLIENT', 'EMPLOYEE')")
    ApplianceDto findById(Long id);

    @PreAuthorize("hasRole('EMPLOYEE')")
    ApplianceDto create(ApplianceDto dto);

    @PreAuthorize("hasRole('EMPLOYEE')")
    ApplianceDto update(Long id, ApplianceDto dto);

    /** @throws com.epam.rd.autocode.assessment.appliances.exception.ResourceInUseException if the appliance is part of an order */
    @PreAuthorize("hasRole('EMPLOYEE')")
    void delete(Long id);

    @PreAuthorize("hasAnyRole('CLIENT', 'EMPLOYEE')")
    Page<ApplianceDto> filter(ApplianceFilter filter, Pageable pageable);
}
