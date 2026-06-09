package ru.tukallo.domainModels;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RateDTO {
    private String currency;
    private BigDecimal rateToRub;
    private LocalDateTime timestamp;
}
