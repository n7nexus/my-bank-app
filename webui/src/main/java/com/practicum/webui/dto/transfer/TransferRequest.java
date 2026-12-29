package com.practicum.webui.dto.transfer;

import java.math.BigDecimal;

public record TransferRequest(String operationId, String fromAccountId, String toAccountId, BigDecimal amount) {
}
