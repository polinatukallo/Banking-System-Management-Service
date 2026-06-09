package ru.tukallo.repositories;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.tukallo.entity.AccountEntity;

import java.util.List;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<AccountEntity, UUID> {

    @EntityGraph(attributePaths = {"owner" , "transactions"})
    List<AccountEntity> findByOwnerUserId(UUID userId);

    @EntityGraph(attributePaths = {"owner" , "transactions"})
    List<AccountEntity> findAll();
}
