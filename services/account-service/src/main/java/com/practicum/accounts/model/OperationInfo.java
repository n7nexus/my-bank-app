package com.practicum.accounts.model;

import com.practicum.accounts.dto.cash.CashInfo;

public record OperationInfo(Integer requestHash, CashInfo result) {
}
