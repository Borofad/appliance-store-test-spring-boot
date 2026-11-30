package com.epam.rd.autocode.assessment.appliances.specification;

import com.epam.rd.autocode.assessment.appliances.dto.filter.EmployeeFilter;
import com.epam.rd.autocode.assessment.appliances.model.Employee;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

import static com.epam.rd.autocode.assessment.appliances.specification.SpecificationUtils.containsIgnoreCase;
import static com.epam.rd.autocode.assessment.appliances.specification.SpecificationUtils.hasText;

public final class EmployeeSpecifications {

    private EmployeeSpecifications() {
    }

    public static Specification<Employee> fromFilter(EmployeeFilter filter) {
        if (filter == null) {
            return Specification.allOf();
        }
        List<Specification<Employee>> specs = new ArrayList<>();
        if (hasText(filter.getQuery())) specs.add(matchesQuery(filter.getQuery()));
        if (hasText(filter.getName())) specs.add(nameContains(filter.getName()));
        if (hasText(filter.getEmail())) specs.add(emailContains(filter.getEmail()));
        if (hasText(filter.getDepartment())) specs.add(departmentContains(filter.getDepartment()));
        return Specification.allOf(specs);
    }

    public static Specification<Employee> matchesQuery(String query) {
        return (root, q, cb) -> cb.or(
                containsIgnoreCase(cb, root.get("name"), query),
                containsIgnoreCase(cb, root.get("email"), query),
                containsIgnoreCase(cb, root.get("department"), query)
        );
    }

    public static Specification<Employee> nameContains(String name) {
        return (root, q, cb) -> containsIgnoreCase(cb, root.get("name"), name);
    }

    public static Specification<Employee> emailContains(String email) {
        return (root, q, cb) -> containsIgnoreCase(cb, root.get("email"), email);
    }

    public static Specification<Employee> departmentContains(String department) {
        return (root, q, cb) -> containsIgnoreCase(cb, root.get("department"), department);
    }
}