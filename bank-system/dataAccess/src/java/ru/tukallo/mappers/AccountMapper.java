package ru.tukallo.mappers;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.tukallo.domainModels.Account;
import ru.tukallo.entity.AccountEntity;

@Mapper(componentModel = "spring", uses = {UserMapper.class, TransactionMapper.class})
public interface AccountMapper {

    @Mapping(target = "owner", source = "owner")
    Account toDomain(AccountEntity accountEntity);

    @Mapping(target = "amount", source = "amount.amount")
    @Mapping(target = "owner", source = "owner")
    @Mapping(target = "owner.accounts", ignore = true)
    AccountEntity toEntity(Account account);
}
