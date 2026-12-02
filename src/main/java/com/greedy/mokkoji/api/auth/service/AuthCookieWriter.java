package com.greedy.mokkoji.api.auth.service;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuthCookieWriter {

    private final AuthCookieFactory authCookieFactory;

    public void writeTokens(
            final HttpServletResponse response,
            final String accessToken,
            final String refreshToken
    ) {
        write(response, authCookieFactory.accessToken(accessToken));
        write(response, authCookieFactory.refreshToken(refreshToken));
    }

    public void writeAccessToken(final HttpServletResponse response, final String accessToken) {
        write(response, authCookieFactory.accessToken(accessToken));
    }

    public void expireTokens(final HttpServletResponse response) {
        write(response, authCookieFactory.expiredAccessToken());
        write(response, authCookieFactory.expiredRefreshToken());
    }

    public void writeAdminTokens(
            final HttpServletResponse response,
            final String accessToken,
            final String refreshToken
    ) {
        write(response, authCookieFactory.adminAccessToken(accessToken));
        write(response, authCookieFactory.adminRefreshToken(refreshToken));
    }

    public void writeAdminAccessToken(final HttpServletResponse response, final String accessToken) {
        write(response, authCookieFactory.adminAccessToken(accessToken));
    }

    public void expireAdminTokens(final HttpServletResponse response) {
        write(response, authCookieFactory.expiredAdminAccessToken());
        write(response, authCookieFactory.expiredAdminRefreshToken());
    }

    private void write(final HttpServletResponse response, final ResponseCookie cookie) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
