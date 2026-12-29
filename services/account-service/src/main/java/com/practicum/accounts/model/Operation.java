package com.practicum.accounts.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "operation")
public class Operation {
    @EmbeddedId
    private OperationId id;
    @Enumerated(EnumType.STRING)
    private OperationType type;
    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    @Column(name = "result_json")
    private String resultJson;
}
