package ru.tukallo.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "Информация о пользователе")
public class UserRequestDto {

    @Schema(description = "Логин")
    private String login;

    @Schema(description = "Пароль")
    private String password;

    @Schema(description = "Имя")
    private String name;

    @Schema(description = "Возраст")
    private Integer age;

    @Schema(description = "Цвет волос")
    private String hairColor;

    @Schema(description = "Пол")
    private String sex;

    @Schema(description = "Роль (ROLE_CLIENT или ROLE_ADMIN)")
    private String role;
}
