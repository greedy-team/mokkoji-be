package com.greedy.mokkoji.api.auth.service;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Optional;

@Component
public class AuthTokenResolver {

    public Optional<String> resolveToken(final HttpServletRequest request) {
        return readCookie(request, AuthCookieFactory.ACCESS_TOKEN_COOKIE);
    }

    public Optional<String> resolveRefreshToken(final HttpServletRequest request) {
        return readCookie(request, AuthCookieFactory.REFRESH_TOKEN_COOKIE);
    }

    // 재발급 요청은 access 쿠키가 만료된 뒤 호출되므로 refresh 쿠키도 인증으로 본다.
    public boolean isCookieAuthenticated(final HttpServletRequest request) {
        return readCookie(request, AuthCookieFactory.ACCESS_TOKEN_COOKIE).isPresent()
                || readCookie(request, AuthCookieFactory.REFRESH_TOKEN_COOKIE).isPresent();
    }

    private Optional<String> readCookie(final HttpServletRequest request, final String name) {
        final Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }
        return Arrays.stream(cookies)
                .filter(cookie -> name.equals(cookie.getName()))
                .map(Cookie::getValue)
                .filter(value -> value != null && !value.isBlank())
                .findFirst();
    }
}
