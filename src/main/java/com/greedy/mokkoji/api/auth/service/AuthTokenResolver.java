package com.greedy.mokkoji.api.auth.service;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Optional;

@Component
public class AuthTokenResolver {

    private static final String ADMIN_PATH = "/admin/";

    /**
     * 관리자 경로는 관리자 쿠키로, 그 외는 사용자 쿠키로 인증한다.
     * 두 세션이 같은 브라우저에 공존하므로 경로에 맞는 쿠키만 읽어야 서로 간섭하지 않는다.
     */
    public Optional<String> resolveToken(final HttpServletRequest request) {
        if (isAdminPath(request)) {
            return readCookie(request, AuthCookieFactory.ADMIN_ACCESS_TOKEN_COOKIE);
        }
        return readCookie(request, AuthCookieFactory.ACCESS_TOKEN_COOKIE);
    }

    private boolean isAdminPath(final HttpServletRequest request) {
        return request.getRequestURI().contains(ADMIN_PATH);
    }

    public Optional<String> resolveRefreshToken(final HttpServletRequest request) {
        return readCookie(request, AuthCookieFactory.REFRESH_TOKEN_COOKIE);
    }

    public Optional<String> resolveAdminRefreshToken(final HttpServletRequest request) {
        return readCookie(request, AuthCookieFactory.ADMIN_REFRESH_TOKEN_COOKIE);
    }

    // 재발급 요청은 access 쿠키가 만료된 뒤 호출되므로 refresh 쿠키도 인증으로 본다.
    public boolean isCookieAuthenticated(final HttpServletRequest request) {
        return readCookie(request, AuthCookieFactory.ACCESS_TOKEN_COOKIE).isPresent()
                || readCookie(request, AuthCookieFactory.REFRESH_TOKEN_COOKIE).isPresent()
                || readCookie(request, AuthCookieFactory.ADMIN_ACCESS_TOKEN_COOKIE).isPresent()
                || readCookie(request, AuthCookieFactory.ADMIN_REFRESH_TOKEN_COOKIE).isPresent();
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
