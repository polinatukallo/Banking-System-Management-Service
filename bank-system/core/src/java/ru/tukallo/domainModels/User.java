package ru.tukallo.domainModels;


import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@ToString
@EqualsAndHashCode(of = "id")
@NoArgsConstructor
@AllArgsConstructor
public class User {
    private UUID id;
    private String login;
    private String name;
    private Integer age;
    private String password;
    private HairColor hairColor;
    private Sex sex;
    private List<User> friends;
    private RoleType role;
}
