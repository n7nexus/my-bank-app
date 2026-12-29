package com.practicum.accounts.mapper;

import com.practicum.accounts.dto.cash.CashAction;
import com.practicum.accounts.model.OperationType;
import org.mapstruct.Mapper;
import org.mapstruct.ValueMapping;

@Mapper(componentModel = "spring")
public interface CashActionMapper {

    @ValueMapping(source = "PUT", target = "MONEY_PUT")
    @ValueMapping(source = "GET", target = "MONEY_GET")
    OperationType toOperationType(CashAction action);
}