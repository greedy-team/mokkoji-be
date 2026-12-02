package com.greedy.mokkoji.api.admin.controller;

import com.greedy.mokkoji.api.admin.dto.request.AdminLoginRequest;
import com.greedy.mokkoji.api.admin.dto.response.AdminLoginResponse;
import com.greedy.mokkoji.api.admin.dto.response.AdminInfoResponse;
import com.greedy.mokkoji.api.admin.dto.response.AdminRefreshResponse;
import com.greedy.mokkoji.api.admin.service.AdminService;
import com.greedy.mokkoji.api.auth.controller.argumentResolver.AuthCredential;
import com.greedy.mokkoji.api.auth.controller.argumentResolver.Authentication;
import com.greedy.mokkoji.api.auth.service.AuthCookieWriter;
import com.greedy.mokkoji.api.auth.service.AuthTokenResolver;
import com.greedy.mokkoji.common.exception.MokkojiException;
import com.greedy.mokkoji.common.response.APISuccessResponse;
import com.greedy.mokkoji.enums.message.FailMessage;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("${api.prefix}/admin")
public class AdminController implements AdminControllerSwagger {
    private final AdminService adminAuthService;
    private final AuthCookieWriter authCookieWriter;
    private final AuthTokenResolver authTokenResolver;

    @PostMapping("/auth/login")
    public ResponseEntity<APISuccessResponse<AdminLoginResponse>> login(
            @RequestBody @Valid final AdminLoginRequest request,
            final HttpServletResponse response
    ) {
        final AdminLoginResponse loginResponse = adminAuthService.login(request.loginId(), request.password());

        authCookieWriter.writeAdminTokens(response, loginResponse.accessToken(), loginResponse.refreshToken());

        return APISuccessResponse.of(HttpStatus.OK, loginResponse);
    }

    @PostMapping("/auth/refresh")
    public ResponseEntity<APISuccessResponse<AdminRefreshResponse>> refresh(
            final HttpServletRequest request,
            final HttpServletResponse response
    ) {
        final String refreshToken = authTokenResolver.resolveAdminRefreshToken(request)
                .orElseThrow(() -> new MokkojiException(FailMessage.UNAUTHORIZED_EMPTY_HEADER));
        final String newAccessToken = adminAuthService.refreshAccessToken(refreshToken);

        authCookieWriter.writeAdminAccessToken(response, newAccessToken);

        return APISuccessResponse.of(HttpStatus.OK, AdminRefreshResponse.of(newAccessToken));
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<APISuccessResponse<Void>> logout(
            final HttpServletRequest request,
            final HttpServletResponse response
    ) {
        // 토큰이 없거나 만료돼도 쿠키는 지워야 한다. 그렇지 않으면 만료된 관리자가 로그아웃할 수 없다.
        adminAuthService.logoutQuietly(authTokenResolver.resolveToken(request).orElse(null));

        authCookieWriter.expireAdminTokens(response);

        return APISuccessResponse.of(HttpStatus.OK, null);
    }

    @GetMapping("/me")
    public ResponseEntity<APISuccessResponse<AdminInfoResponse>> getAdminInfo(
            @Authentication final AuthCredential authCredential
    ) {
        final AdminInfoResponse response = adminAuthService.getAdminInfo(authCredential.authRole(), authCredential.accountId());
        return APISuccessResponse.of(HttpStatus.OK, response);
    }
}
