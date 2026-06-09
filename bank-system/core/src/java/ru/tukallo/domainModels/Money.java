package ru.tukallo.domainModels;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class Money {

    private BigDecimal amount;

    public Money() {
        this.amount = BigDecimal.ZERO;
    }

    public Money(BigDecimal amount) {
        if (amount != null && amount.compareTo(BigDecimal.ZERO) >= 0) {
            this.amount = amount;
        } else {
            throw new IllegalArgumentException("Amount should be > 0 and not null");
        }
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Money add(Money other) {
        return new Money(this.amount.add(other.amount));
    }

    public Money subtract(Money other) {
        return new Money(this.amount.subtract(other.amount));
    }

    public Money multiply(BigDecimal multiplier) {
        return new Money(this.amount.multiply(multiplier));
    }
}
