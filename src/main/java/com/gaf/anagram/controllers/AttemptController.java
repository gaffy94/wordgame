package com.gaf.anagram.controllers;

import com.gaf.anagram.entities.ScoredAttempt;
import com.gaf.anagram.services.AttemptService;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Optional;

@RestController
public class AttemptController {
    private final AttemptService attempts;

    public AttemptController(AttemptService attempts) {
        this.attempts = attempts;
    }

    @PostMapping("/api/anagram/attempts")
    public ResponseEntity<?> start(Principal player, @RequestBody StartRequest request) {
        if (request.mode == null) {
            return ResponseEntity.badRequest().build();
        }
        Optional<ScoredAttempt> result = attempts.start(player.getName(), request.mode);
        if (!result.isPresent()) {
            return ResponseEntity.status(401).body("Sign in to play a scored timed game.");
        }
        return ResponseEntity.ok().header("X-Server-Time", Long.toString(System.currentTimeMillis()))
                .body(result.get());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Void> invalidMode() {
        return ResponseEntity.badRequest().build();
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> unavailable() {
        return ResponseEntity.status(503).body("Unable to verify your account. Please try again.");
    }

    public static class StartRequest {
        public ScoredAttempt.Mode mode;
    }
}
