package com.practicum.accounts.model;

import com.practicum.accounts.dto.cash.CashInfo;

import java.math.BigDecimal;
import java.util.Optional;

public record OperationInfo(OperationType type, BigDecimal amount, Optional<CashInfo> result) {
}
