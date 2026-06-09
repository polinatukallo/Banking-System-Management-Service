package ru.tukallo.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.UUID;

@Data
@Schema(description = "Информация о друге (упрощенная)")
public class UserFriendsResponseDto {

    @Schema(description = "Уникальный идентификатор пользователя")
    private UUID id;

    @Schema(description = "Логин")
    private String login;

    @Schema(description = "Имя")
    private String name;
}
