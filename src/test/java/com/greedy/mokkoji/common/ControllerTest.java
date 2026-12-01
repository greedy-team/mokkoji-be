package com.greedy.mokkoji.common;

import com.greedy.mokkoji.api.auth.controller.argumentResolver.AuthCredential;
import com.greedy.mokkoji.api.external.AppDataS3Client;
import com.greedy.mokkoji.api.jwt.JwtUtil;
import com.greedy.mokkoji.api.user.service.TokenService;
import com.greedy.mokkoji.db.user.entity.User;
import com.greedy.mokkoji.enums.auth.AuthRole;
import io.restassured.RestAssured;
import io.restassured.response.ExtractableResponse;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class ControllerTest extends AbstractTest {
    @Autowired
    protected JwtUtil jwtUtil;

    @Value("${api.prefix}")
    protected String prefixUrl;

    @MockitoBean
    protected AppDataS3Client appDataS3Client;

    @MockitoBean
    protected TokenService tokenService;

    @LocalServerPort
    private int port;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
    }

    /**
     * 쿠키 인증된 상태 변경 요청은 CsrfOriginInterceptor 가 Origin 을 검사한다.
     * 브라우저가 실제로 보내는 값과 같도록 테스트에서도 허용된 Origin 을 붙인다.
     */
    protected static final String ALLOWED_ORIGIN = "http://localhost:3000";

    protected String accessTokenCookieOf(final User user) {
        return jwtUtil.generateAccessToken(new AuthCredential(AuthRole.USER, user.getId()));
    }

    protected String refreshTokenCookieOf(final User user) {
        return jwtUtil.generateRefreshToken(new AuthCredential(AuthRole.USER, user.getId()));
    }

    protected <T> T getDataFromResponse(ExtractableResponse<Response> response, Class<T> clazz) {
        return response.jsonPath().getObject("data", clazz);
    }
}
