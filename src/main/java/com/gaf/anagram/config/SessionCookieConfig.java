package com.gaf.anagram.config;

import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.stereotype.Component;

import javax.servlet.ServletContext;
import javax.servlet.SessionTrackingMode;
import java.util.EnumSet;

@Component
public class SessionCookieConfig implements ServletContextInitializer {
    @Override
    public void onStartup(ServletContext context) {
        // Keep session IDs out of URLs, referrers and JavaScript-accessible storage.
        context.setSessionTrackingModes(EnumSet.of(SessionTrackingMode.COOKIE));
        context.getSessionCookieConfig().setSecure(true);
        context.getSessionCookieConfig().setHttpOnly(true);
    }
}
