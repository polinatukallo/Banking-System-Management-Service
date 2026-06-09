package ru.tukallo.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ru.tukallo.AccountService;
import ru.tukallo.dto.response.AccountResponseDto;
import ru.tukallo.dto.response.TransactionResponseDto;
import ru.tukallo.exceptions.IncorrectDataException;
import ru.tukallo.mappers.PresentationMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/accounts")
@Tag(name = "Accounts", description = "Управление счетами")
@RequiredArgsConstructor
public class AccountController {
    private final AccountService accountService;
    private final PresentationMapper presentationMapper;

    @PostMapping("/{id}/deposit")
    @PreAuthorize("@accountService.getAccountById(#a0).owner.id.toString() == principal.id")
    @Operation(summary = "Пополнение счета")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Счет успешно пополнен"),
            @ApiResponse(responseCode = "400", description = "Некорректная сумма пополнения"),
            @ApiResponse(responseCode = "404", description = "Счет не найден"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера"),
            @ApiResponse(responseCode = "403", description = "У Вас нет прав")
    })
    public void deposit(
            @PathVariable("id") UUID id,
            @RequestParam("amount") BigDecimal amount) {
        accountService.deposit(id, amount);
    }

    @PostMapping("/{id}/withdraw")
    @PreAuthorize("@accountService.getAccountById(#a0).owner.id.toString() == principal.id")
    @Operation(summary = "Снятие со счета")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Средства успешно сняты"),
            @ApiResponse(responseCode = "400", description = "Недостаточно средств или некорректная сумма"),
            @ApiResponse(responseCode = "404", description = "Счет не найден"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера"),
            @ApiResponse(responseCode = "403", description = "У Вас нет прав")
    })
    public void withdraw(
            @PathVariable("id") UUID id,
            @RequestParam("amount") BigDecimal amount) {
        accountService.withdraw(id, amount);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or #userId.toString() == principal.id")
    @Operation(summary = "Открыть счет")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Счет успешно открыт"),
            @ApiResponse(responseCode = "400", description = "Сумма должна быть положительна"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера"),
            @ApiResponse(responseCode = "403", description = "У Вас нет прав")
    })
    public AccountResponseDto createAccount(
            @RequestParam("userId") UUID userId,
            @RequestParam("initialAmount") BigDecimal initialAmount) {
        return presentationMapper.toDto(accountService.createAccount(userId, initialAmount));
    }

    @PostMapping("/transfer")
    @PreAuthorize("@accountService.getAccountById(#a0).owner.id.toString() == principal.id")
    @Operation(summary = "Перевод между счетами")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Перевод успешно выполнен"),
            @ApiResponse(responseCode = "400", description = "Ошибка перевода (недостаточно средств)"),
            @ApiResponse(responseCode = "404", description = "Один из счетов не найден"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера"),
            @ApiResponse(responseCode = "403", description = "У Вас нет прав")
    })
    public void transfer(
            @RequestParam("from") UUID fromAccountId,
            @RequestParam("to") UUID toAccountId,
            @RequestParam("amount") BigDecimal amount) {
        accountService.transfer(fromAccountId, toAccountId, amount);
    }

    @GetMapping("/{id}/transactions")
    @PreAuthorize("hasRole('ADMIN') or @accountService.getAccountById(#a0).owner.id.toString() == principal.id")
    @Operation(summary = "История транзакций аккаунта")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Список транзакций получен"),
            @ApiResponse(responseCode = "404", description = "Аккаунт не найден"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера"),
            @ApiResponse(responseCode = "403", description = "У Вас нет прав")
    })
    public List<TransactionResponseDto> getHistory(
            @PathVariable("id") UUID id,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "currency", required = false) String currency) {
        return accountService.getTransactions(id, type, currency).stream()
                .map(presentationMapper::toDto)
                .toList();
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Получение всех аккаунтов")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Список всех аккаунтов успешно получен"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера"),
            @ApiResponse(responseCode = "403", description = "У Вас нет прав")
    })
    public List<AccountResponseDto> getAllAccounts() {
        return accountService.getAllAccounts().stream()
                .map(presentationMapper::toDto)
                .toList();
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasRole('ADMIN') or #userId.toString() == principal.id")
    @Operation(summary = "Получение аккаунтов по ID пользователя")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Список аккаунтов пользователя получен"),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера"),
            @ApiResponse(responseCode = "403", description = "У Вас нет прав")
    })
    public List<AccountResponseDto> getUserAccounts(@PathVariable("userId") UUID userId) {
        return accountService.getAccounts(userId).stream()
                .map(presentationMapper::toDto)
                .toList();
    }

    @GetMapping("/{id}/balance")
    @PreAuthorize("hasRole('ADMIN') or @accountService.getAccountById(#a0).owner.id.toString() == principal.id")
    @Operation(summary = "Получение баланса в заданной валюте")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Успешно"),
            @ApiResponse(responseCode = "400", description = "Некорректный код валюты"),
            @ApiResponse(responseCode = "404", description = "Валюта не найдена"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера"),
            @ApiResponse(responseCode = "403", description = "У Вас нет прав")
    })
    public ResponseEntity<BigDecimal> getBalanceInCurrency(
            @PathVariable("id") UUID id,
            @RequestParam("currency") String currency) {
        if (currency == null || currency.length() != 3) {
            throw new IncorrectDataException("Currency code must be exactly 3 characters");
        }
        return ResponseEntity.ok(accountService.getBalanceInCurrency(id, currency));
    }
}
