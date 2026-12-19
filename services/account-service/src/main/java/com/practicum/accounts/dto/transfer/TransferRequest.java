package com.practicum.accounts.dto.transfer;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TransferRequest(@NotNull String operationId, String fromAccountId, String toAccountId, BigDecimal amount) {
}
