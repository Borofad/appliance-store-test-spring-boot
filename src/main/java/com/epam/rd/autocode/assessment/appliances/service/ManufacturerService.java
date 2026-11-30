package com.epam.rd.autocode.assessment.appliances.service;

import com.epam.rd.autocode.assessment.appliances.dto.ManufacturerDto;
import com.epam.rd.autocode.assessment.appliances.dto.filter.ManufacturerFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Manufacturers. Access (checked by Spring Security method security, in addition to the URL rules):
 * every operation is for employees only.
 */
public interface ManufacturerService {

    /** Paged, sorted search by name; an empty query returns everything. */
    @PreAuthorize("hasRole('EMPLOYEE')")
    Page<ManufacturerDto> search(String query, Pageable pageable);

    /** All manufacturers sorted by name (for dropdowns). */
    @PreAuthorize("hasRole('EMPLOYEE')")
    List<ManufacturerDto> findAll();

    @PreAuthorize("hasRole('EMPLOYEE')")
    ManufacturerDto findById(Long id);

    @PreAuthorize("hasRole('EMPLOYEE')")
    ManufacturerDto create(ManufacturerDto dto);

    @PreAuthorize("hasRole('EMPLOYEE')")
    ManufacturerDto update(Long id, ManufacturerDto dto);

    /** @throws com.epam.rd.autocode.assessment.appliances.exception.ResourceInUseException if appliances still use this manufacturer */
    @PreAuthorize("hasRole('EMPLOYEE')")
    void delete(Long id);

    @PreAuthorize("hasRole('EMPLOYEE')")
    Page<ManufacturerDto> filter(ManufacturerFilter filter, Pageable pageable);
}
