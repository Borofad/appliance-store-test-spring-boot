package com.epam.rd.autocode.assessment.appliances.security;

import com.epam.rd.autocode.assessment.appliances.repository.OrdersRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * A custom security expression: "does this order belong to this client?"
 *
 * It is used inside method-security annotations, for example on OrderService:
 * <pre>
 *   &#64;PreAuthorize("hasRole('EMPLOYEE') or (hasRole('CLIENT') and &#64;orderSecurity.isOwner(#id, authentication.name))")
 * </pre>
 * The bean name "orderSecurity" is what the {@code @orderSecurity} in the expression refers to.
 * The client is identified by the login name (the email exactly as stored), which is what
 * {@code authentication.name} returns.
 */
@Component("orderSecurity")
@RequiredArgsConstructor
public class OrderSecurity {

    private final OrdersRepository ordersRepository;

    public boolean isOwner(Long orderId, String clientEmail) {
        return orderId != null
                && clientEmail != null
                && ordersRepository.existsByIdAndClientEmail(orderId, clientEmail);
    }
}
