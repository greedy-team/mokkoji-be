package com.greedy.mokkoji.api.admin.service;

import com.greedy.mokkoji.api.admin.dto.response.AdminLoginResponse;
import com.greedy.mokkoji.api.admin.dto.response.AdminInfoResponse;
import com.greedy.mokkoji.api.auth.controller.argumentResolver.AuthCredential;
import com.greedy.mokkoji.api.auth.dto.TokenPair;
import com.greedy.mokkoji.api.auth.service.ManageAuthorizer;
import com.greedy.mokkoji.api.jwt.JwtUtil;
import com.greedy.mokkoji.api.user.service.TokenService;
import com.greedy.mokkoji.common.exception.MokkojiException;
import com.greedy.mokkoji.db.admin.entity.Admin;
import com.greedy.mokkoji.db.admin.repository.AdminRepository;
import com.greedy.mokkoji.enums.auth.AuthRole;
import com.greedy.mokkoji.enums.message.FailMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final ManageAuthorizer manageAuthorizer;
    private final JwtUtil jwtUtil;

    @Transactional
    public AdminLoginResponse login(final String loginId, final String password) {
        final Admin admin = adminRepository.findByLoginId(loginId)
                .orElseThrow(() -> new MokkojiException(FailMessage.UNAUTHORIZED_ADMIN_LOGIN));

        if (!passwordEncoder.matches(password, admin.getPassword())) {
            throw new MokkojiException(FailMessage.UNAUTHORIZED_ADMIN_LOGIN);
        }

        final TokenPair tokenPair = tokenService.issueTokens(AuthRole.ADMIN, admin.getId());
        return AdminLoginResponse.of(
                tokenPair.accessToken(),
                tokenPair.refreshToken(),
                admin.getRole(),
                admin.getUniversityCode()
        );
    }

    @Transactional(readOnly = true)
    public String refreshAccessToken(final String refreshToken) {
        final AuthCredential credential = jwtUtil.getCredentialFromToken(refreshToken);
        final Long adminId = credential.accountId();

        if (credential.authRole() != AuthRole.ADMIN) {
            throw new MokkojiException(FailMessage.FORBIDDEN_ADMIN);
        }

        final String storedRefreshToken = tokenService.getRefreshToken(AuthRole.ADMIN, adminId);
        if (storedRefreshToken == null || !storedRefreshToken.equals(refreshToken)) {
            throw new MokkojiException(FailMessage.UNAUTHORIZED);
        }

        if (!adminRepository.existsById(adminId)) {
            throw new MokkojiException(FailMessage.NOT_FOUND_ADMIN);
        }

        return jwtUtil.generateAccessToken(new AuthCredential(AuthRole.ADMIN, adminId));
    }

    /**
     * 토큰이 없거나 유효하지 않아도 예외를 던지지 않는다.
     * 로그아웃은 쿠키를 지우는 것이 목적이므로 만료된 관리자도 성공해야 한다.
     */
    @Transactional
    public void logoutQuietly(final String accessToken) {
        if (accessToken == null) {
            return;
        }
        try {
            final AuthCredential credential = jwtUtil.getCredentialFromToken(accessToken);
            if (credential.authRole() == AuthRole.ADMIN) {
                tokenService.deleteRefreshToken(AuthRole.ADMIN, credential.accountId());
            }
        } catch (MokkojiException e) {
            // 만료·위조 토큰이면 지울 대상을 알 수 없다. 쿠키 삭제만으로 충분하다.
        }
    }

    @Transactional(readOnly = true)
    public AdminInfoResponse getAdminInfo(final AuthRole authRole, final Long adminId) {
        manageAuthorizer.validateAdminAuth(authRole, adminId);

        final Admin admin = adminRepository.findById(adminId)
                .orElseThrow(() -> new MokkojiException(FailMessage.NOT_FOUND_ADMIN));

        return AdminInfoResponse.of(admin.getRole(), admin.getUniversityCode());
    }
}
