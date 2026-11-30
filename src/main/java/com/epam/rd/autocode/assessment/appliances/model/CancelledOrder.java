package com.epam.rd.autocode.assessment.appliances.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Cancellation preserves the approved order and its history; it does not represent a refund. */
@Entity
@Table(name = "cancelled_order")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CancelledOrder {

    @Id
    @Column(name = "order_id")
    private Long orderId;
}