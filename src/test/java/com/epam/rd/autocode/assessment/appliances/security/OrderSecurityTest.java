package com.epam.rd.autocode.assessment.appliances.security;

import com.epam.rd.autocode.assessment.appliances.repository.OrdersRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderSecurityTest {

    @Mock
    private OrdersRepository ordersRepository;

    private OrderSecurity orderSecurity;

    @BeforeEach
    void setUp() {
        orderSecurity = new OrderSecurity(ordersRepository);
    }

    @Test
    void isOwner_trueWhenTheOrderBelongsToThatClient() {
        when(ordersRepository.existsByIdAndClientEmail(5L, "anna@x.com")).thenReturn(true);

        assertTrue(orderSecurity.isOwner(5L, "anna@x.com"));
    }

    @Test
    void isOwner_falseWhenTheOrderBelongsToSomeoneElse_orDoesNotExist() {
        when(ordersRepository.existsByIdAndClientEmail(5L, "anna@x.com")).thenReturn(false);

        assertFalse(orderSecurity.isOwner(5L, "anna@x.com"));
    }

    @Test
    void isOwner_falseForMissingValues_withoutAskingTheDatabase() {
        assertFalse(orderSecurity.isOwner(null, "anna@x.com"));
        assertFalse(orderSecurity.isOwner(5L, null));

        verifyNoInteractions(ordersRepository);
    }
}
