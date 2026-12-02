package com.greedy.mokkoji.common.handler;

import com.greedy.mokkoji.api.auth.config.CsrfProperties;
import com.greedy.mokkoji.api.auth.service.AuthTokenResolver;
import com.greedy.mokkoji.common.exception.MokkojiException;
import com.greedy.mokkoji.enums.message.FailMessage;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

@Slf4j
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
            // 이 인터셉터는 RequestLogInterceptor 보다 먼저 실행되어 요청 로그가 남지 않는다.
            log.warn("[CSRF 차단] {} {} | Origin: {}",
                    request.getMethod(), request.getRequestURI(), origin);
            throw new MokkojiException(FailMessage.FORBIDDEN_INVALID_ORIGIN);
        }

        return true;
    }
}
