package com.epam.rd.autocode.assessment.appliances.specification;

import com.epam.rd.autocode.assessment.appliances.dto.filter.ClientFilter;
import com.epam.rd.autocode.assessment.appliances.model.BlockedClient;
import com.epam.rd.autocode.assessment.appliances.model.Client;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

import static com.epam.rd.autocode.assessment.appliances.specification.SpecificationUtils.containsIgnoreCase;
import static com.epam.rd.autocode.assessment.appliances.specification.SpecificationUtils.hasText;

public final class ClientSpecifications {

    private ClientSpecifications() {
    }

    public static Specification<Client> fromFilter(ClientFilter filter) {
        if (filter == null) {
            return Specification.allOf();
        }
        List<Specification<Client>> specs = new ArrayList<>();
        if (hasText(filter.getQuery())) specs.add(matchesQuery(filter.getQuery()));
        if (hasText(filter.getName())) specs.add(nameContains(filter.getName()));
        if (hasText(filter.getEmail())) specs.add(emailContains(filter.getEmail()));
        if (hasText(filter.getCard())) specs.add(cardContains(filter.getCard()));
        if (filter.getBlocked() != null) specs.add(isBlocked(filter.getBlocked()));
        return Specification.allOf(specs);
    }

    public static Specification<Client> matchesQuery(String query) {
        return (root, q, cb) -> cb.or(
                containsIgnoreCase(cb, root.get("name"), query),
                containsIgnoreCase(cb, root.get("email"), query)
        );
    }

    public static Specification<Client> nameContains(String name) {
        return (root, q, cb) -> containsIgnoreCase(cb, root.get("name"), name);
    }

    public static Specification<Client> emailContains(String email) {
        return (root, q, cb) -> containsIgnoreCase(cb, root.get("email"), email);
    }

    public static Specification<Client> cardContains(String card) {
        return (root, q, cb) -> containsIgnoreCase(cb, root.get("card"), card);
    }

    public static Specification<Client> isBlocked(boolean blocked) {
        return (root, query, cb) -> {
            Subquery<Long> subquery = query.subquery(Long.class);
            Root<BlockedClient> bc = subquery.from(BlockedClient.class);
            subquery.select(bc.get("clientId")).where(cb.equal(bc.get("clientId"), root.get("id")));
            return blocked ? cb.exists(subquery) : cb.not(cb.exists(subquery));
        };
    }
}