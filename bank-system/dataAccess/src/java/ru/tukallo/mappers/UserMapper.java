package ru.tukallo.mappers;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.tukallo.domainModels.User;
import ru.tukallo.entity.UserEntity;

@Mapper(componentModel = "spring")
public interface UserMapper {
    @Mapping(target = "id", source = "userId")
    @Mapping(target = "friends", ignore = true)
    User toDomain(UserEntity userEntity);

    @Mapping(target = "userId", source = "id")
    @Mapping(target = "accounts", ignore = true)
    @Mapping(target = "friends", ignore = true)
    UserEntity toEntity(User user);
}
