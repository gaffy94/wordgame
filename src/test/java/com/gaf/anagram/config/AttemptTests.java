package com.gaf.anagram.config;

import com.gaf.anagram.dao.ScoredAttemptDao;
import com.gaf.anagram.dao.UserDao;
import com.gaf.anagram.entities.User;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import javax.servlet.http.Cookie;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AttemptTests {
    @Autowired MockMvc mvc;
    @Autowired UserDao users;
    @Autowired ScoredAttemptDao attempts;
    User player;

    @BeforeEach
    void setup() {
        attempts.deleteAll();
        users.deleteAll();
        player = new User();
        player.setEmail("test@example.org");
        player.setUserName("test");
        player.setPasswordHash(new BCryptPasswordEncoder(4).encode("secret"));
        users.save(player);
    }

    MockHttpSession login() throws Exception {
        return (MockHttpSession) mvc.perform(post("/login").secure(true)
                .param("username", player.getEmail()).param("password", "secret"))
                .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
    }

    MockHttpServletRequestBuilder start(String mode) {
        return post("/api/anagram/attempts").secure(true).contentType("application/json")
                .content("{\"mode\":\"" + mode + "\",\"playerId\":99999}");
    }

    @Test
    void sessionCookieIsProtectedAndNeverRewrittenIntoUrls() throws Exception {
        java.util.Properties config = new java.util.Properties();
        try (java.io.InputStream input = java.nio.file.Files.newInputStream(
                java.nio.file.Paths.get("src/main/resources/application.properties"))) {
            config.load(input);
        }
        assertEquals("true", config.getProperty("server.servlet.session.cookie.secure"));
        assertEquals("true", config.getProperty("server.servlet.session.cookie.http-only"));
        assertEquals("cookie", config.getProperty("server.servlet.session.tracking-modes"));
        assertEquals("30m", config.getProperty("server.servlet.session.timeout"));
    }

    @Test
    void sessionReuseAndOwnership() throws Exception {
        MockHttpSession session = login();
        mvc.perform(start("EASY").session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.playerId").value(player.getId().intValue()));
        session.setAttribute(SessionActivityFilter.LAST_ACTIVE, System.currentTimeMillis() - 1790000);
        mvc.perform(start("HARD").session(session)).andExpect(status().isOk());
        assertEquals(2, attempts.count());
    }

    @Test
    void expiresAtThirtyMinutes() throws Exception {
        assertFalse(SessionActivityFilter.expired(0, 1799999));
        assertTrue(SessionActivityFilter.expired(0, 1800000));
        MockHttpSession session = login();
        session.setAttribute(SessionActivityFilter.LAST_ACTIVE, System.currentTimeMillis() - 1800000);
        mvc.perform(start("EASY").session(session)).andExpect(status().isUnauthorized());
        assertTrue(session.isInvalid());
        assertEquals(0, attempts.count());
    }

    @Test
    void rejectsGuestsBadCredentialsAndRevokedCookies() throws Exception {
        mvc.perform(start("EASY").secure(false)).andExpect(status().is3xxRedirection());
        mvc.perform(post("/login").secure(true).param("username", player.getEmail())
                .param("password", "wrong")).andExpect(status().isUnauthorized());
        mvc.perform(start("EASY")).andExpect(status().isUnauthorized());
        MockHttpSession session = login();
        String id = session.getId();
        mvc.perform(post("/logout").secure(true).session(session)).andExpect(status().isOk());
        assertTrue(session.isInvalid());
        for (String token : new String[]{id, "malformed"}) {
            mvc.perform(start("EASY").cookie(new Cookie("JSESSIONID", token)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(content().string("Sign in to play a scored timed game."));
        }
        assertEquals(0, attempts.count());
    }

    @Autowired org.springframework.jdbc.core.JdbcTemplate database;

    @Test
    void accountLookupFailureDoesNotCreateAttempt() throws Exception {
        MockHttpSession session = login();
        database.execute("alter table users rename to unavailable_users");
        try {
            mvc.perform(start("HARD").session(session)).andExpect(status().isServiceUnavailable())
                    .andExpect(content().string("Unable to verify your account. Please try again."));
            assertEquals(0, attempts.count());
        } finally {
            database.execute("alter table unavailable_users rename to users");
        }
    }

    @Test
    void simultaneousStartsShareDeadlineAndId() throws Exception {
        MockHttpSession session = login();
        CyclicBarrier barrier = new CyclicBarrier(2);
        Callable<String> request = () -> {
            barrier.await(5, TimeUnit.SECONDS);
            return mvc.perform(start("MEDIUM").session(session)).andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
        };
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<String> first = pool.submit(request);
            Future<String> second = pool.submit(request);
            assertEquals(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            assertEquals(1, attempts.count());
        } finally {
            pool.shutdownNow();
        }
    }
}
