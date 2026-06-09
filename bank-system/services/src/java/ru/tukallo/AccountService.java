package ru.tukallo;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.tukallo.domainModels.Account;
import ru.tukallo.domainModels.RateDTO;
import ru.tukallo.domainModels.Transaction;
import ru.tukallo.entity.AccountEntity;
import ru.tukallo.entity.RoleEntity;
import ru.tukallo.entity.TransactionEntity;
import ru.tukallo.entity.TransactionTypeEntity;
import ru.tukallo.entity.UserEntity;
import ru.tukallo.exceptions.EntityNotFoundException;
import ru.tukallo.exceptions.InsufficientFundsException;
import ru.tukallo.mappers.AccountMapper;
import ru.tukallo.mappers.TransactionMapper;
import ru.tukallo.repositories.AccountRepository;
import ru.tukallo.repositories.TransactionRepository;
import ru.tukallo.repositories.UserRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountService {
    private static final BigDecimal FRIEND_COMMISSION = BigDecimal.valueOf(0.03);
    private static final BigDecimal REGULAR_COMMISSION = BigDecimal.valueOf(0.10);

    private final AccountRepository accountRepository;
    private final AccountMapper accountMapper;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final TransactionMapper transactionMapper;
    private final RatesCacheService ratesCacheService;

    @Transactional(readOnly = true)
    public List<Account> getAccounts(UUID userId) {
        if (userId == null) {
            throw new EntityNotFoundException("User not found");
        }
        return accountRepository.findByOwnerUserId(userId).stream()
                .map(accountMapper::toDomain)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Account> getAllAccounts() {
        return accountRepository.findAll().stream()
                .map(accountMapper::toDomain)
                .toList();
    }

    @Transactional(readOnly = true)
    public Account getAccountById(UUID accountId) {
        if (accountId == null) {
            throw new EntityNotFoundException("Account was not found");
        }
        return accountRepository.findById(accountId)
                .map(accountMapper::toDomain)
                .orElseThrow(() -> new EntityNotFoundException("Account not found"));
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InsufficientFundsException("Amount must be positive");
        }
    }

    @Transactional
    public void deposit(UUID accountId, BigDecimal amount) {
        validateAmount(amount);

        AccountEntity accountEntity = accountRepository.findById(accountId)
                .orElseThrow(() -> new EntityNotFoundException("Account not found"));

        accountEntity.setAmount(accountEntity.getAmount().add(amount));
        accountRepository.save(accountEntity);

        TransactionEntity transactionEntity = new TransactionEntity();
        transactionEntity.setTransactionId(UUID.randomUUID());
        transactionEntity.setAccount(accountEntity);
        transactionEntity.setAmount(amount);
        transactionEntity.setTransactionType(TransactionTypeEntity.DEPOSIT);
        transactionRepository.save(transactionEntity);
    }

    @Transactional
    public void withdraw(UUID accountId, BigDecimal amount) {
        validateAmount(amount);

        AccountEntity accountEntity = accountRepository.findById(accountId)
                .orElseThrow(() -> new EntityNotFoundException("Account not found"));

        if (accountEntity.getAmount().compareTo(amount) < 0) {
            throw new InsufficientFundsException("Insufficient funds");
        }

        accountEntity.setAmount(accountEntity.getAmount().subtract(amount));
        accountRepository.save(accountEntity);

        TransactionEntity transactionEntity = new TransactionEntity();
        transactionEntity.setTransactionId(UUID.randomUUID());
        transactionEntity.setAccount(accountEntity);
        transactionEntity.setAmount(amount);
        transactionEntity.setTransactionType(TransactionTypeEntity.WITHDRAW);
        transactionRepository.save(transactionEntity);
    }

    @Transactional
    public void transfer(UUID fromAccountId, UUID toAccountId, BigDecimal amount) {
        validateAmount(amount);

        AccountEntity fromAccount = accountRepository.findById(fromAccountId)
                .orElseThrow(() -> new EntityNotFoundException("Sender account not found"));

        AccountEntity toAccount = accountRepository.findById(toAccountId)
                .orElseThrow(() -> new EntityNotFoundException("Receiver account not found"));

        UserEntity fromOwner = fromAccount.getOwner();
        UserEntity toOwner = toAccount.getOwner();

        BigDecimal commission = BigDecimal.ZERO;
        if (!fromOwner.getUserId().equals(toOwner.getUserId())) {
            UserEntity fromOwnerWithFriends = userRepository.findWithFriendsByUserId(fromOwner.getUserId())
                    .orElse(fromOwner);

            boolean areFriends = fromOwnerWithFriends.getFriends().stream()
                    .anyMatch(f -> f.getUserId().equals(toOwner.getUserId()));

            commission = areFriends
                    ? amount.multiply(FRIEND_COMMISSION)
                    : amount.multiply(REGULAR_COMMISSION);
        }

        BigDecimal totalDebit = amount.add(commission);

        if (fromAccount.getAmount().compareTo(totalDebit) < 0) {
            throw new InsufficientFundsException("Insufficient funds");
        }

        fromAccount.setAmount(fromAccount.getAmount().subtract(totalDebit));
        toAccount.setAmount(toAccount.getAmount().add(amount));

        accountRepository.save(fromAccount);
        accountRepository.save(toAccount);

        TransactionEntity fromTransaction = new TransactionEntity();
        fromTransaction.setTransactionId(UUID.randomUUID());
        fromTransaction.setAccount(fromAccount);
        fromTransaction.setAmount(totalDebit);
        fromTransaction.setTransactionType(TransactionTypeEntity.TRANSFER);
        transactionRepository.save(fromTransaction);

        TransactionEntity toTransaction = new TransactionEntity();
        toTransaction.setTransactionId(UUID.randomUUID());
        toTransaction.setAccount(toAccount);
        toTransaction.setAmount(amount);
        toTransaction.setTransactionType(TransactionTypeEntity.DEPOSIT);
        transactionRepository.save(toTransaction);
    }

    @Transactional
    public Account createAccount(UUID userId, BigDecimal initialAmount) {
        validateAmount(initialAmount);

        UserEntity ownerEntity = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        if (ownerEntity.getRole() == RoleEntity.ROLE_ADMIN) {
            throw new AccessDeniedException("Администратор не может иметь счет");
        }

        AccountEntity accountEntity = new AccountEntity();
        accountEntity.setAccountId(UUID.randomUUID());
        accountEntity.setAmount(initialAmount);
        accountEntity.setOwner(ownerEntity);

        AccountEntity savedEntity = accountRepository.save(accountEntity);
        return accountMapper.toDomain(savedEntity);
    }

    @Transactional(readOnly = true)
    public List<Transaction> getTransactions(UUID accountId, String type, String currency) {
        List<Transaction> transactions = (type != null
                ? transactionRepository.findByTransactionTypeAndAccountAccountId(type, accountId)
                : transactionRepository.findByAccountAccountId(accountId))
                .stream()
                .map(transactionMapper::toDomain)
                .toList();

        if (currency != null) {
            RateDTO rate = ratesCacheService.getRate(currency);
            BigDecimal rateValue = rate.getRateToRub();
            transactions.forEach(transaction -> {
                BigDecimal converted = transaction.getAmount().getAmount()
                        .divide(rateValue, 2, RoundingMode.HALF_UP);
                transaction.setAmount(new ru.tukallo.domainModels.Money(converted));
            });
        }

        return transactions;
    }

    @Transactional(readOnly = true)
    public BigDecimal getBalanceInCurrency(UUID accountId, String currency) {
        Account account = getAccountById(accountId);
        RateDTO rate = ratesCacheService.getRate(currency);
        return account.getAmount().getAmount()
                .divide(rate.getRateToRub(), 2, RoundingMode.HALF_UP);
    }
}
