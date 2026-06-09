package ru.tukallo.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Schema(description = "Данные о транзакции")
public class TransactionResponseDto {

    @Schema(description = "ID транзакции")
    private UUID transactionId;

    @Schema(description = "Сумма операции")
    private BigDecimal amount;

    @Schema(description = "Тип операции")
    private String transactionType;
}
