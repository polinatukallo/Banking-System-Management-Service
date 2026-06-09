package ru.tukallo.domainModels;

import lombok.Data;
import ru.tukallo.exceptions.InsufficientFundsException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
public class Account {

    public Account() {}

    private UUID accountId;

    private Money amount = new Money(BigDecimal.ZERO);

    private User owner;

    private List<Transaction> transactions = new ArrayList<>();

    public void deposit(BigDecimal value) {
        this.amount = new Money(this.amount.getAmount().add(value));
    }

    public void withdraw(BigDecimal value) {
        if (this.amount.getAmount().compareTo(value) < 0) {
            throw new InsufficientFundsException("Insufficient funds");
        }
        this.amount = new Money(this.amount.getAmount().subtract(value));
    }


}
