package ru.tukallo.mappers;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.tukallo.domainModels.Account;
import ru.tukallo.domainModels.Money;
import ru.tukallo.domainModels.Transaction;
import ru.tukallo.domainModels.User;
import ru.tukallo.dto.request.UserRequestDto;
import ru.tukallo.dto.response.AccountResponseDto;
import ru.tukallo.dto.response.TransactionResponseDto;
import ru.tukallo.dto.response.UserFriendsResponseDto;
import ru.tukallo.dto.response.UserResponseDto;

import java.math.BigDecimal;
import java.util.List;

@Mapper(componentModel = "spring")
public interface PresentationMapper {
    UserResponseDto toDto(User user);

    @Mapping(target = "ownerId", source = "owner.id")
    @Mapping(target = "amount", source = "amount.amount")
    AccountResponseDto toDto(Account account);

    @Mapping(target = "friends", ignore = true)
    @Mapping(target = "id", ignore = true)
    User toDomain(UserRequestDto dto);

    Account toDomain(AccountResponseDto dto);

    @Mapping(target = "amount", source = "amount.amount")
    TransactionResponseDto toDto(Transaction transaction);

    @Mapping(target = "id", source = "id")
    UserFriendsResponseDto toFriendsDto(User user);

    List<UserFriendsResponseDto> toFriendsDtoList(List<User> users);

    List<UserResponseDto> toResponseList(List<User> users);

    default Money mapToMoney(BigDecimal value) {
        return value != null ? new Money(value) : null;
    }

    default BigDecimal mapFromMoney(Money value) {
        return value != null ? value.getAmount() : null;
    }
}
