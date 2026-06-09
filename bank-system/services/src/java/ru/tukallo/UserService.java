package ru.tukallo;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.tukallo.domainModels.User;
import ru.tukallo.entity.RoleEntity;
import ru.tukallo.exceptions.EntityAlreadyExist;
import ru.tukallo.exceptions.EntityNotFoundException;
import ru.tukallo.exceptions.IncorrectDataException;
import ru.tukallo.mappers.UserMapper;
import ru.tukallo.repositories.UserRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<User> getAllUsers(String login) {
        if (login != null) {
            return userRepository.findAllByLogin(login).stream()
                    .map(userMapper::toDomain)
                    .toList();
        }
        return userRepository.findAll().stream()
                .map(userMapper::toDomain)
                .toList();
    }

    @Transactional
    public User createUser(User user) {
        if (!userRepository.findAllByLogin(user.getLogin()).isEmpty()) {
            throw new EntityAlreadyExist("User with login " + user.getLogin() + " already exists");
        }
        if (user.getId() == null) {
            user.setId(UUID.randomUUID());
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return userMapper.toDomain(userRepository.save(userMapper.toEntity(user)));
    }

    @Transactional(readOnly = true)
    public List<User> getUserFriends(UUID userId) {
        var userEntity = userRepository.findWithFriendsByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        return userEntity.getFriends().stream()
                .map(userMapper::toDomain)
                .toList();
    }

    @Transactional
    public void addFriend(UUID userId, UUID friendId) {
        if (userId.equals(friendId)) {
            throw new IncorrectDataException("You cannot add yourself as a friend");
        }

        var userEntity = userRepository.findWithFriendsByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        var friendEntity = userRepository.findWithFriendsByUserId(friendId)
                .orElseThrow(() -> new EntityNotFoundException("Friend not found"));

        if (userEntity.getRole() == RoleEntity.ROLE_ADMIN || friendEntity.getRole() == RoleEntity.ROLE_ADMIN) {
            throw new AccessDeniedException("Один из пользователей является администратором");
        }

        if (userEntity.getFriends().contains(friendEntity)) {
            throw new EntityAlreadyExist("Users are already friends");
        }

        userEntity.getFriends().add(friendEntity);
        friendEntity.getFriends().add(userEntity);

        userRepository.save(userEntity);
        userRepository.save(friendEntity);
    }

    @Transactional
    public void removeFriend(UUID userId, UUID friendId) {
        var userEntity = userRepository.findWithFriendsByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        var friendEntity = userRepository.findWithFriendsByUserId(friendId)
                .orElseThrow(() -> new EntityNotFoundException("Friend not found"));

        if (!userEntity.getFriends().contains(friendEntity)) {
            throw new IncorrectDataException("Users are not friends");
        }

        userEntity.getFriends().remove(friendEntity);
        friendEntity.getFriends().remove(userEntity);
        userRepository.save(userEntity);
        userRepository.save(friendEntity);
    }

    @Transactional(readOnly = true)
    public Optional<User> findByLogin(String login) {
        return userRepository.findByLogin(login)
                .map(userMapper::toDomain);
    }

    @Transactional(readOnly = true)
    public User getUserById(UUID id) {
        return userRepository.findById(id)
                .map(userMapper::toDomain)
                .orElseThrow(() -> new EntityNotFoundException("User not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<User> getAllUsersFiltered(String sex, String hairColor) {
        return userRepository.findAll().stream()
                .map(userMapper::toDomain)
                .filter(u -> sex == null || (u.getSex() != null && u.getSex().name().equals(sex)))
                .filter(u -> hairColor == null || (u.getHairColor() != null && u.getHairColor().name().equals(hairColor)))
                .toList();
    }
}
