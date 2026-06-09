package ru.tukallo.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ru.tukallo.UserService;
import ru.tukallo.domainModels.User;
import ru.tukallo.dto.request.UserRequestDto;
import ru.tukallo.dto.response.UserFriendsResponseDto;
import ru.tukallo.dto.response.UserResponseDto;
import ru.tukallo.mappers.PresentationMapper;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "Управление пользователем")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;
    private final PresentationMapper presentationMapper;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Создать нового пользователя")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Пользователь создан"),
            @ApiResponse(responseCode = "409", description = "Пользователь уже существует"),
            @ApiResponse(responseCode = "400", description = "Некорректные данные"),
            @ApiResponse(responseCode = "403", description = "У Вас нет прав")
    })
    public UserResponseDto createUser(@RequestBody UserRequestDto dto) {
        return presentationMapper.toDto(userService.createUser(presentationMapper.toDomain(dto)));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Получение всех пользователей с фильтрацией")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Успешно"),
            @ApiResponse(responseCode = "403", description = "У Вас нет прав")
    })
    public List<UserResponseDto> getAllUsers(
            @RequestParam(value = "gender", required = false) String gender,
            @RequestParam(value = "hairColor", required = false) String hairColor) {
        return userService.getAllUsersFiltered(gender, hairColor).stream()
                .map(presentationMapper::toDto)
                .toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @userService.getUserById(#a0).login == principal.username")
    @Operation(summary = "Получение информации о пользователе")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Информация успешно запрошена"),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден"),
            @ApiResponse(responseCode = "403", description = "У Вас нет прав")
    })
    public UserResponseDto getUser(@PathVariable("id") UUID id) {
        return presentationMapper.toDto(userService.getUserById(id));
    }

    @GetMapping("/me")
    @Operation(summary = "Информация обо мне")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Информация успешно запрошена"),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден")
    })
    public UserResponseDto getMe(Principal principal) {
        return presentationMapper.toDto(userService.findByLogin(principal.getName()).orElseThrow());
    }

    @PostMapping("/{id}/friends/{friendId}")
    @PreAuthorize("@userService.getUserById(#a0).login == principal.username")
    @Operation(summary = "Добавить друга")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Друг успешно добавлен"),
            @ApiResponse(responseCode = "400", description = "Нельзя добавить самого себя в друзья"),
            @ApiResponse(responseCode = "404", description = "Один из пользователей не найден"),
            @ApiResponse(responseCode = "403", description = "У Вас нет прав")
    })
    public void addFriend(
            @PathVariable("id") UUID id,
            @PathVariable("friendId") UUID friendId) {
        userService.addFriend(id, friendId);
    }

    @DeleteMapping("/{id}/friends/{friendId}")
    @PreAuthorize("@userService.getUserById(#a0).login == principal.username")
    @Operation(summary = "Удалить пользователя из друзей")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Друг успешно удален"),
            @ApiResponse(responseCode = "404", description = "Один из пользователей не найден"),
            @ApiResponse(responseCode = "403", description = "У Вас нет прав")
    })
    public void removeFriend(
            @PathVariable("id") UUID id,
            @PathVariable("friendId") UUID friendId) {
        userService.removeFriend(id, friendId);
    }

    @GetMapping("/{id}/friends")
    @PreAuthorize("hasRole('ADMIN') or @userService.getUserById(#a0).login == principal.username")
    @Operation(summary = "Список друзей пользователя")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Список друзей получен"),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден"),
            @ApiResponse(responseCode = "403", description = "У Вас нет прав")
    })
    public ResponseEntity<List<UserFriendsResponseDto>> getFriends(
            @Parameter(description = "ID пользователя") @PathVariable("id") UUID id) {
        List<User> friends = userService.getUserFriends(id);
        return ResponseEntity.ok(presentationMapper.toFriendsDtoList(friends));
    }
}
