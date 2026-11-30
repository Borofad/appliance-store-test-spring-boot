package com.epam.rd.autocode.assessment.appliances.repository;

import com.epam.rd.autocode.assessment.appliances.model.BlockedClient;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BlockedClientRepository extends JpaRepository<BlockedClient, Long> {
}