package com.gaf.anagram.services;

import com.gaf.anagram.dao.ScoredAttemptDao;
import com.gaf.anagram.dao.UserDao;
import com.gaf.anagram.entities.ScoredAttempt;
import com.gaf.anagram.entities.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AttemptService {
    private final UserDao users;
    private final ScoredAttemptDao attempts;

    public AttemptService(UserDao users, ScoredAttemptDao attempts) {
        this.users = users;
        this.attempts = attempts;
    }

    @Transactional
    public Optional<ScoredAttempt> start(String email, ScoredAttempt.Mode mode) {
        // Lock the account even when there is no attempt row to lock yet.
        return users.findLockedByEmail(email).map(User::getId).map(playerId -> {
            long now = System.currentTimeMillis();
            return attempts.findByPlayerIdAndModeAndExpiresAtGreaterThan(playerId, mode, now)
                    .orElseGet(() -> attempts.save(new ScoredAttempt(playerId, mode, now)));
        });
    }
}
