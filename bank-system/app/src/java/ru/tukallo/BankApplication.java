package ru.tukallo;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.tukallo.entity.HairColorEntity;
import ru.tukallo.entity.RoleEntity;
import ru.tukallo.entity.SexEntity;
import ru.tukallo.entity.UserEntity;
import ru.tukallo.repositories.UserRepository;

import java.util.ArrayList;

@SpringBootApplication
@EnableJpaRepositories(basePackages = "ru.tukallo.repositories")
public class BankApplication {
    public static void main(String[] args) {
        SpringApplication.run(BankApplication.class, args);
    }

    @Bean
    public CommandLineRunner initAdmin(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            if (userRepository.findByLogin("admin").isEmpty()) {
                UserEntity admin = new UserEntity(
                        "admin",
                        null,
                        passwordEncoder.encode("admin123"),
                        RoleEntity.ROLE_ADMIN,
                        "Administrator",
                        30,
                        SexEntity.MALE,
                        HairColorEntity.BLACK,
                        new ArrayList<>(),
                        new ArrayList<>()
                );
                userRepository.save(admin);
            }
        };
    }
}
