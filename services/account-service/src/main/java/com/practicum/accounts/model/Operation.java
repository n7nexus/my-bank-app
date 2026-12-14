package com.practicum.accounts.model;

import jakarta.persistence.*;
import lombok.*;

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
    @Column(name = "result_json")
    private String resultJson;
    @Column(name = "request_hash")
    private Integer requestHash;
}
