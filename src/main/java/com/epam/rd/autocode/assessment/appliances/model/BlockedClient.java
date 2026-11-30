package com.epam.rd.autocode.assessment.appliances.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "blocked_client")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BlockedClient {

    @Id
    @Column(name = "client_id")
    private Long clientId;
}