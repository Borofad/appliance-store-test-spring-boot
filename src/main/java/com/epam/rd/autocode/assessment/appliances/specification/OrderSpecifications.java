package com.epam.rd.autocode.assessment.appliances.specification;

import com.epam.rd.autocode.assessment.appliances.dto.filter.OrderFilter;
import com.epam.rd.autocode.assessment.appliances.model.Appliance;
import com.epam.rd.autocode.assessment.appliances.model.CancelledOrder;
import com.epam.rd.autocode.assessment.appliances.model.Employee;
import com.epam.rd.autocode.assessment.appliances.model.OrderRow;
import com.epam.rd.autocode.assessment.appliances.model.Orders;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.epam.rd.autocode.assessment.appliances.specification.SpecificationUtils.containsIgnoreCase;
import static com.epam.rd.autocode.assessment.appliances.specification.SpecificationUtils.hasText;

public final class OrderSpecifications {

    private OrderSpecifications() {
    }

    public static Specification<Orders> fromFilter(OrderFilter filter, String clientEmail) {
        List<Specification<Orders>> specs = new ArrayList<>();
        if (hasText(clientEmail)) {
            specs.add(hasClientEmail(clientEmail));
        }
        if (filter != null) {
            if (hasText(filter.getStatus())) specs.add(hasStatus(filter.getStatus()));
            if (!hasText(clientEmail) && hasText(filter.getClientName())) {
                specs.add(clientNameContains(filter.getClientName()));
            }
            if (hasText(filter.getEmployeeName())) specs.add(employeeNameContains(filter.getEmployeeName()));
            if (hasText(filter.getApplianceName())) specs.add(containsApplianceNamed(filter.getApplianceName()));
        }
        return Specification.allOf(specs);
    }

    public static Specification<Orders> hasClientEmail(String email) {
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        return (root, q, cb) -> cb.equal(cb.lower(root.get("client").get("email")), normalized);
    }

    public static Specification<Orders> clientNameContains(String clientName) {
        return (root, q, cb) -> containsIgnoreCase(cb, root.get("client").get("name"), clientName);
    }

    public static Specification<Orders> employeeNameContains(String employeeName) {
        return (root, q, cb) -> {
            Join<Orders, Employee> employee = root.join("employee", JoinType.LEFT);
            return containsIgnoreCase(cb, employee.get("name"), employeeName);
        };
    }

    public static Specification<Orders> hasStatus(String status) {
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        return (root, query, cb) -> {
            Subquery<Long> cancelledSubquery = query.subquery(Long.class);
            Root<CancelledOrder> cancelled = cancelledSubquery.from(CancelledOrder.class);
            cancelledSubquery.select(cancelled.get("orderId"))
                    .where(cb.equal(cancelled.get("orderId"), root.get("id")));

            return switch (normalized) {
                case "PENDING" -> cb.isFalse(root.get("approved"));
                case "APPROVED" -> cb.and(cb.isTrue(root.get("approved")), cb.not(cb.exists(cancelledSubquery)));
                case "CANCELLED" -> cb.exists(cancelledSubquery);
                default -> cb.conjunction();
            };
        };
    }

    public static Specification<Orders> containsApplianceNamed(String applianceName) {
        return (root, query, cb) -> {
            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Orders> subOrder = subquery.from(Orders.class);
            Join<Orders, OrderRow> rowJoin = subOrder.join("orderRowSet");
            Join<OrderRow, Appliance> applianceJoin = rowJoin.join("appliance");
            subquery.select(subOrder.get("id")).where(
                    cb.equal(subOrder.get("id"), root.get("id")),
                    containsIgnoreCase(cb, applianceJoin.get("name"), applianceName)
            );
            return cb.exists(subquery);
        };
    }
}