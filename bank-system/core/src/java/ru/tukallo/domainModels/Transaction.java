package ru.tukallo.domainModels;

import lombok.Data;

import java.util.UUID;

@Data
public class Transaction {

    public Transaction() {}

    public Transaction(Account account, Money amount, TransactionType transactionType) {
        this.account = account;
        this.amount = amount;
        this.transactionType = transactionType;
    }

    private UUID transactionId;

    private Account account;

    private Money amount;

    private TransactionType transactionType;

}
