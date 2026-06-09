package ru.tukallo.mappers;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.tukallo.domainModels.Money;
import ru.tukallo.domainModels.Transaction;
import ru.tukallo.domainModels.TransactionType;
import ru.tukallo.entity.TransactionEntity;
import ru.tukallo.entity.TransactionTypeEntity;

import java.math.BigDecimal;

@Mapper(componentModel = "spring")
public interface TransactionMapper {

    @Mapping(target = "account", ignore = true)
    @Mapping(target = "amount", source = "amount")
    Transaction toDomain(TransactionEntity transactionEntity);

    @Mapping(target = "account", ignore = true)
    @Mapping(target = "amount", source = "amount")
    @Mapping(target = "transactionType", source = "transactionType")
    TransactionEntity toEntity(Transaction transaction);

    default BigDecimal mapMoneyToBigDecimal(Money value) {
        return value != null ? value.getAmount() : null;
    }

    default Money mapBigDecimalToMoney(BigDecimal value) {
        return value != null ? new Money(value) : null;
    }

    default TransactionTypeEntity mapTransactionTypeToEntity(TransactionType type) {
        return type != null ? TransactionTypeEntity.valueOf(type.name()) : null;
    }

    default TransactionType mapTransactionTypeFromEntity(TransactionTypeEntity type) {
        return type != null ? TransactionType.valueOf(type.name()) : null;
    }
}
