package ru.tukallo.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.UUID;

@Data
@Schema(description = "Информация о пользователе")
public class UserResponseDto {

    @Schema(description = "Уникальный идентификатор пользователя")
    private UUID id;

    @Schema(description = "Логин")
    private String login;

    @Schema(description = "Имя")
    private String name;

    @Schema(description = "Возраст")
    private Integer age;

    @Schema(description = "Цвет волос")
    private String hairColor;

    @Schema(description = "Пол")
    private String sex;

    @Schema(description = "Роль")
    private String role;
}
