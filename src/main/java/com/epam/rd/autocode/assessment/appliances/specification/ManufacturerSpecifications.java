package com.epam.rd.autocode.assessment.appliances.specification;

import com.epam.rd.autocode.assessment.appliances.dto.filter.ManufacturerFilter;
import com.epam.rd.autocode.assessment.appliances.model.Appliance;
import com.epam.rd.autocode.assessment.appliances.model.Manufacturer;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

import static com.epam.rd.autocode.assessment.appliances.specification.SpecificationUtils.containsIgnoreCase;
import static com.epam.rd.autocode.assessment.appliances.specification.SpecificationUtils.hasText;

public final class ManufacturerSpecifications {

    private ManufacturerSpecifications() {
    }

    public static Specification<Manufacturer> fromFilter(ManufacturerFilter filter) {
        if (filter == null) {
            return Specification.allOf();
        }
        List<Specification<Manufacturer>> specs = new ArrayList<>();
        if (hasText(filter.getQuery())) specs.add(nameContains(filter.getQuery()));
        if (hasText(filter.getName())) specs.add(nameContains(filter.getName()));
        if (filter.getInUse() != null) specs.add(isInUse(filter.getInUse()));
        return Specification.allOf(specs);
    }

    public static Specification<Manufacturer> nameContains(String name) {
        return (root, q, cb) -> containsIgnoreCase(cb, root.get("name"), name);
    }

    public static Specification<Manufacturer> isInUse(boolean inUse) {
        return (root, query, cb) -> {
            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Appliance> appliance = subquery.from(Appliance.class);
            subquery.select(appliance.get("id"))
                    .where(cb.equal(appliance.get("manufacturer").get("id"), root.get("id")));
            return inUse ? cb.exists(subquery) : cb.not(cb.exists(subquery));
        };
    }
}