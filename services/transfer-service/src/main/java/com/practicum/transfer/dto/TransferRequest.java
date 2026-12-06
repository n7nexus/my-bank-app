package com.practicum.transfer.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TransferRequest(String fromAccountId, String toAccountId, @NotNull @DecimalMin(value = "0") BigDecimal amount) {
}
