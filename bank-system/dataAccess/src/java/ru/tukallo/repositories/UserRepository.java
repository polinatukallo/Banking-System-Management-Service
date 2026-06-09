package ru.tukallo.repositories;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.tukallo.entity.UserEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<UserEntity, UUID> {

    @EntityGraph(attributePaths = {"friends"})
    List<UserEntity> findAllByLogin(String login);

    @EntityGraph(attributePaths = {"friends"})
    Optional<UserEntity> findWithFriendsByUserId(UUID userId);

    @EntityGraph(attributePaths = {"friends"})
    Optional<UserEntity> findByLogin(String login);
}
