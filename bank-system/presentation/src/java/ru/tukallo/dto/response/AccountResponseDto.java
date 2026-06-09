package ru.tukallo.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Schema(description = "Информация о банковском счете")
public class AccountResponseDto {

    @Schema(description = "Идентификатор счета")
    private UUID accountId;

    @Schema(description = "Текущий баланс")
    private BigDecimal amount;

    @Schema(description = "ID владельца счета")
    private UUID ownerId;
}
