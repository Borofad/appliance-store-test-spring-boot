package com.epam.rd.autocode.assessment.appliances.service;

import com.epam.rd.autocode.assessment.appliances.dto.EmployeeDto;
import com.epam.rd.autocode.assessment.appliances.dto.filter.EmployeeFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Employees. Access (checked by Spring Security method security, in addition to the URL rules):
 * every operation is for employees only.
 */
public interface EmployeeService {

    /** Paged, sorted search by name, email or department; empty query returns everything. */
    @PreAuthorize("hasRole('EMPLOYEE')")
    Page<EmployeeDto> search(String query, Pageable pageable);

    @PreAuthorize("hasRole('EMPLOYEE')")
    EmployeeDto findById(Long id);

    /** For the logged-in employee (the login name is the email). */
    @PreAuthorize("hasRole('EMPLOYEE')")
    EmployeeDto findByEmail(String email);

    /** Creates the employee; the password is stored as a BCrypt hash. */
    @PreAuthorize("hasRole('EMPLOYEE')")
    EmployeeDto create(EmployeeDto dto);

    /** Updates the employee; an empty password keeps the current one. */
    @PreAuthorize("hasRole('EMPLOYEE')")
    EmployeeDto update(Long id, EmployeeDto dto);

    /** @throws com.epam.rd.autocode.assessment.appliances.exception.ResourceInUseException if the employee approved orders */
    @PreAuthorize("hasRole('EMPLOYEE')")
    void delete(Long id);

    @PreAuthorize("hasRole('EMPLOYEE')")
    Page<EmployeeDto> filter(EmployeeFilter filter, Pageable pageable);
}
