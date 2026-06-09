package ru.tukallo.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Schema(description = "Данные о транзакции")
public class TransactionRequestDto {

    @Schema(description = "ID транзакции")
    private UUID transactionId;

    @Schema(description = "Сумма операции")
    private BigDecimal amount;

    @Schema(description = "Тип операции")
    private String transactionType;

    @Schema(description = "ID аккаунта")
    private UUID accountId;
}
