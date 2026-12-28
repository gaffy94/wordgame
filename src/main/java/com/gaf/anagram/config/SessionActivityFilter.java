package com.gaf.anagram.config;

import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;
import java.time.Duration;

class SessionActivityFilter extends OncePerRequestFilter {
    static final String LAST_ACTIVE = SessionActivityFilter.class.getName() + ".lastActive";
    private static final long TIMEOUT = Duration.ofMinutes(30).toMillis();

    static boolean expired(long lastActive, long now) {
        return now - lastActive >= TIMEOUT;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws IOException, ServletException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            synchronized (session) {
                Long last = (Long) session.getAttribute(LAST_ACTIVE);
                long now = System.currentTimeMillis();
                if (expired(last == null ? session.getCreationTime() : last, now)) {
                    session.invalidate();
                } else {
                    session.setAttribute(LAST_ACTIVE, now);
                }
            }
        }
        chain.doFilter(request, response);
    }
}
