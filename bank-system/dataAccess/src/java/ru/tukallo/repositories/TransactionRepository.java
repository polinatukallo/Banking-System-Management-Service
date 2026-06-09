package ru.tukallo.repositories;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.tukallo.entity.TransactionEntity;

import java.util.List;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<TransactionEntity, UUID> {

    @EntityGraph(attributePaths = {"account"})
    List<TransactionEntity> findByTransactionTypeAndAccountAccountId(String type, UUID accountId);

    @EntityGraph(attributePaths = {"account"})
    List<TransactionEntity> findByAccountAccountId(UUID accountId);
}
