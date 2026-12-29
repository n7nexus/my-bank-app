package com.practicum.accounts.repository;

import com.practicum.accounts.model.Operation;
import com.practicum.accounts.model.OperationId;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface OperationRepository extends JpaRepository<Operation, OperationId> {
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Transactional
    @Query("update Operation o set o.resultJson = :result where o.id.originatorId = :#{#id.originatorId} and o.id.uuid = :#{#id.uuid}")
    void complete(@Param("id") OperationId id, @Param("result") String result);
}
