package com.gaf.anagram.services;

import com.gaf.anagram.dao.UserDao;
import com.gaf.anagram.entities.User;
import com.gaf.anagram.models.Login;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class Authenticate {
    private final UserDao users;
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();

    public Authenticate(UserDao users) {
        this.users = users;
    }

    public boolean doAuthenticate(Login login) {
        return users.findByEmail(login.getUsername())
                .map(User::getPasswordHash)
                .filter(hash -> passwords.matches(login.getPassword(), hash))
                .isPresent();
    }
}
