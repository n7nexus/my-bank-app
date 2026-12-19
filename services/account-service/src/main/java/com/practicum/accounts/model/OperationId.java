package com.practicum.accounts.model;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@Embeddable
public class OperationId implements Serializable {
    @Column(name = "uuid", nullable = false, updatable = false)
    private String uuid;

    @Column(name = "originator_id", nullable = false, updatable = false)
    private String originatorId;
}