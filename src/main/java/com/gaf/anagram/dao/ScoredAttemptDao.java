package com.gaf.anagram.dao;

import com.gaf.anagram.entities.ScoredAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ScoredAttemptDao extends JpaRepository<ScoredAttempt, Long> {
    Optional<ScoredAttempt> findByPlayerIdAndModeAndExpiresAtGreaterThan(
            Long playerId, ScoredAttempt.Mode mode, long now);
}
