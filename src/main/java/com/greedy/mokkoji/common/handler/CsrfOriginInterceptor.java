package com.greedy.mokkoji.common.handler;

import com.greedy.mokkoji.api.auth.config.CsrfProperties;
import com.greedy.mokkoji.api.auth.service.AuthTokenResolver;
import com.greedy.mokkoji.common.exception.MokkojiException;
import com.greedy.mokkoji.enums.message.FailMessage;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

/**
 * 쿠키는 브라우저가 자동으로 실어주므로 다른 출처에서도 인증된 요청이 성립한다.
 * 그래서 상태를 바꾸는 요청에 한해 Origin 을 검사한다.
 */
@Component
@RequiredArgsConstructor
public class CsrfOriginInterceptor implements HandlerInterceptor {

    private static final Set<String> STATE_CHANGING_METHODS = Set.of(
            HttpMethod.POST.name(),
            HttpMethod.PUT.name(),
            HttpMethod.PATCH.name(),
            HttpMethod.DELETE.name()
    );

    private final AuthTokenResolver authTokenResolver;
    private final CsrfProperties csrfProperties;

    @Override
    public boolean preHandle(
            final HttpServletRequest request,
            final HttpServletResponse response,
            final Object handler
    ) {
        if (CorsUtils.isPreFlightRequest(request)) {
            return true;
        }

        if (!STATE_CHANGING_METHODS.contains(request.getMethod())) {
            return true;
        }

        if (!authTokenResolver.isCookieAuthenticated(request)) {
            return true;
        }

        final String origin = request.getHeader(HttpHeaders.ORIGIN);
        if (!csrfProperties.isAllowed(origin)) {
            throw new MokkojiException(FailMessage.FORBIDDEN_INVALID_ORIGIN);
        }

        return true;
    }
}
