package com.gaf.anagram.dao;

import com.gaf.anagram.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.jpa.repository.Lock;
import javax.persistence.LockModeType;
import java.util.Optional;

@Repository
public interface UserDao extends JpaRepository<User, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findLockedByEmail(String email);

    Optional<User> findByUserName(String username);

    Optional<User> findByEmail(String username);
}
