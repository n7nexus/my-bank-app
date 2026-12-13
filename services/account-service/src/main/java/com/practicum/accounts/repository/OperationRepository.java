package com.practicum.accounts.repository;

import com.practicum.accounts.model.Operation;
import com.practicum.accounts.model.OperationId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OperationRepository extends JpaRepository<Operation, OperationId> {
}
