package com.gaf.anagram.entities;

import javax.persistence.*;

@Entity
@Table(name = "scored_attempts", indexes = @Index(columnList = "player_id, mode, expires_at"))
public class ScoredAttempt {
    public enum Mode { EASY, MEDIUM, HARD }

    @Id
    @GeneratedValue
    private Long id;

    @Column(name = "player_id", nullable = false)
    private Long playerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Mode mode;

    private long startedAt;

    @Column(name = "expires_at")
    private long expiresAt;

    protected ScoredAttempt() {}

    public ScoredAttempt(Long playerId, Mode mode, long now) {
        this.playerId = playerId;
        this.mode = mode;
        this.startedAt = now;
        this.expiresAt = now + 120_000L;
    }

    public Long getId() { return id; }
    public Long getPlayerId() { return playerId; }
    public Mode getMode() { return mode; }
    public long getStartedAt() { return startedAt; }
    public long getExpiresAt() { return expiresAt; }
}
