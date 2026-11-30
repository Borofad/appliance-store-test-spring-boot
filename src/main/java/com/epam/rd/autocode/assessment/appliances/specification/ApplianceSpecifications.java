package com.epam.rd.autocode.assessment.appliances.specification;

import com.epam.rd.autocode.assessment.appliances.dto.filter.ApplianceFilter;
import com.epam.rd.autocode.assessment.appliances.model.Appliance;
import com.epam.rd.autocode.assessment.appliances.model.Category;
import com.epam.rd.autocode.assessment.appliances.model.PowerType;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static com.epam.rd.autocode.assessment.appliances.specification.SpecificationUtils.containsIgnoreCase;
import static com.epam.rd.autocode.assessment.appliances.specification.SpecificationUtils.hasText;

public final class ApplianceSpecifications {

    private ApplianceSpecifications() {
    }

    public static Specification<Appliance> fromFilter(ApplianceFilter filter) {
        if (filter == null) {
            return Specification.allOf();
        }
        List<Specification<Appliance>> specs = new ArrayList<>();
        if (hasText(filter.getQuery())) specs.add(matchesQuery(filter.getQuery()));
        if (hasText(filter.getName())) specs.add(nameContains(filter.getName()));
        if (hasText(filter.getModel())) specs.add(modelContains(filter.getModel()));
        if (hasText(filter.getManufacturerName())) specs.add(manufacturerNameContains(filter.getManufacturerName()));
        if (filter.getCategory() != null) specs.add(hasCategory(filter.getCategory()));
        if (filter.getPowerType() != null) specs.add(hasPowerType(filter.getPowerType()));
        if (filter.getMinPower() != null) specs.add(powerAtLeast(filter.getMinPower()));
        if (filter.getMaxPower() != null) specs.add(powerAtMost(filter.getMaxPower()));
        if (filter.getMinPrice() != null) specs.add(priceAtLeast(filter.getMinPrice()));
        if (filter.getMaxPrice() != null) specs.add(priceAtMost(filter.getMaxPrice()));
        return Specification.allOf(specs);
    }

    public static Specification<Appliance> matchesQuery(String query) {
        return (root, q, cb) -> cb.or(
                containsIgnoreCase(cb, root.get("name"), query),
                containsIgnoreCase(cb, root.get("model"), query),
                containsIgnoreCase(cb, root.get("manufacturer").get("name"), query)
        );
    }

    public static Specification<Appliance> nameContains(String name) {
        return (root, q, cb) -> containsIgnoreCase(cb, root.get("name"), name);
    }

    public static Specification<Appliance> modelContains(String model) {
        return (root, q, cb) -> containsIgnoreCase(cb, root.get("model"), model);
    }

    public static Specification<Appliance> manufacturerNameContains(String manufacturerName) {
        return (root, q, cb) -> containsIgnoreCase(cb, root.get("manufacturer").get("name"), manufacturerName);
    }

    public static Specification<Appliance> hasCategory(Category category) {
        return (root, q, cb) -> cb.equal(root.get("category"), category);
    }

    public static Specification<Appliance> hasPowerType(PowerType powerType) {
        return (root, q, cb) -> cb.equal(root.get("powerType"), powerType);
    }

    public static Specification<Appliance> powerAtLeast(Integer minPower) {
        return (root, q, cb) -> cb.greaterThanOrEqualTo(root.get("power"), minPower);
    }

    public static Specification<Appliance> powerAtMost(Integer maxPower) {
        return (root, q, cb) -> cb.lessThanOrEqualTo(root.get("power"), maxPower);
    }

    public static Specification<Appliance> priceAtLeast(BigDecimal minPrice) {
        return (root, q, cb) -> cb.greaterThanOrEqualTo(root.get("price"), minPrice);
    }

    public static Specification<Appliance> priceAtMost(BigDecimal maxPrice) {
        return (root, q, cb) -> cb.lessThanOrEqualTo(root.get("price"), maxPrice);
    }
}