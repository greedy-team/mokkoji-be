package com.greedy.mokkoji.auth.controller;

import com.greedy.mokkoji.api.auth.controller.argumentResolver.AuthCredential;
import com.greedy.mokkoji.api.auth.dto.TokenPair;
import com.greedy.mokkoji.api.auth.service.AuthCookieFactory;
import com.greedy.mokkoji.common.ControllerTest;
import com.greedy.mokkoji.common.fixture.Fixture;
import com.greedy.mokkoji.db.admin.entity.Admin;
import com.greedy.mokkoji.db.admin.repository.AdminRepository;
import com.greedy.mokkoji.enums.auth.AuthRole;
import com.greedy.mokkoji.enums.message.FailMessage;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.ExtractableResponse;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@SuppressWarnings("NonAsciiCharacters")
@DisplayName("관리자 쿠키 인증")
class AdminCookieAuthTest extends ControllerTest {

    private static final String RAW_PASSWORD = "adminPassword1!";

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Admin admin;

    @BeforeEach
    void prepareAdmin() {
        adminRepository.deleteAll();
        admin = adminRepository.save(Admin.builder()
                .loginId("cookie-admin@test.com")
                .password(passwordEncoder.encode(RAW_PASSWORD))
                .role(Fixture.createAdmin().getRole())
                .build());
    }

    private String accessTokenOf(final Admin target) {
        return jwtUtil.generateAccessToken(new AuthCredential(AuthRole.ADMIN, target.getId()));
    }

    // TokenService 가 MockitoBean 이라 스텁 없이는 null 이 반환된다.
    private void stubIssuedTokens(final Admin target) {
        final AuthCredential credential = new AuthCredential(AuthRole.ADMIN, target.getId());
        given(tokenService.issueTokens(AuthRole.ADMIN, target.getId()))
                .willReturn(new TokenPair(
                        jwtUtil.generateAccessToken(credential),
                        jwtUtil.generateRefreshToken(credential)
                ));
    }

    @Test
    void 관리자_로그인_응답은_인증_쿠키를_내려준다() {
        stubIssuedTokens(admin);

        final ExtractableResponse<Response> response = RestAssured.given().log().all()
                .contentType(ContentType.JSON)
                .body("{\"loginId\":\"" + admin.getLoginId() + "\",\"password\":\"" + RAW_PASSWORD + "\"}")
                .when()
                .post(prefixUrl + "/admin/auth/login")
                .then().log().all()
                .extract();

        assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(response.cookie(AuthCookieFactory.ADMIN_ACCESS_TOKEN_COOKIE)).isNotBlank();
        assertThat(response.cookie(AuthCookieFactory.ADMIN_REFRESH_TOKEN_COOKIE)).isNotBlank();
    }

    @Test
    void 로그인_쿠키는_HttpOnly로_내려간다() {
        stubIssuedTokens(admin);

        final ExtractableResponse<Response> response = RestAssured.given().log().all()
                .contentType(ContentType.JSON)
                .body("{\"loginId\":\"" + admin.getLoginId() + "\",\"password\":\"" + RAW_PASSWORD + "\"}")
                .when()
                .post(prefixUrl + "/admin/auth/login")
                .then().log().all()
                .extract();

        assertThat(response.detailedCookie(AuthCookieFactory.ADMIN_ACCESS_TOKEN_COOKIE).isHttpOnly()).isTrue();
        assertThat(response.detailedCookie(AuthCookieFactory.ADMIN_REFRESH_TOKEN_COOKIE).isHttpOnly()).isTrue();
    }

    @Test
    void access_token_쿠키만으로_관리자_API가_동작한다() {
        final ExtractableResponse<Response> response = RestAssured.given().log().all()
                .cookie(AuthCookieFactory.ADMIN_ACCESS_TOKEN_COOKIE, accessTokenOf(admin))
                .when()
                .get(prefixUrl + "/admin/me")
                .then().log().all()
                .extract();

        assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
    }

    @Test
    void 쿠키가_없으면_관리자_API는_401을_응답한다() {
        final ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .get(prefixUrl + "/admin/me")
                .then().log().all()
                .extract();

        assertThat(response.statusCode()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
        assertThat(response.jsonPath().getInt("code"))
                .isEqualTo(FailMessage.UNAUTHORIZED_EMPTY_HEADER.getCode());
    }

    @Test
    void refresh_쿠키로_access_token_쿠키를_갱신한다() {
        final String refreshToken = jwtUtil.generateRefreshToken(new AuthCredential(AuthRole.ADMIN, admin.getId()));
        given(tokenService.getRefreshToken(AuthRole.ADMIN, admin.getId())).willReturn(refreshToken);

        final ExtractableResponse<Response> response = RestAssured.given().log().all()
                .cookie(AuthCookieFactory.ADMIN_REFRESH_TOKEN_COOKIE, refreshToken)
                .header("Origin", ALLOWED_ORIGIN)
                .when()
                .post(prefixUrl + "/admin/auth/refresh")
                .then().log().all()
                .extract();

        assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(response.cookie(AuthCookieFactory.ADMIN_ACCESS_TOKEN_COOKIE)).isNotBlank();
    }

    @Test
    void 유저_refresh_토큰으로는_관리자_재발급이_되지_않는다() {
        final String userRefreshToken = jwtUtil.generateRefreshToken(
                new AuthCredential(AuthRole.USER, admin.getId()));

        final ExtractableResponse<Response> response = RestAssured.given().log().all()
                .cookie(AuthCookieFactory.ADMIN_REFRESH_TOKEN_COOKIE, userRefreshToken)
                .header("Origin", ALLOWED_ORIGIN)
                .when()
                .post(prefixUrl + "/admin/auth/refresh")
                .then().log().all()
                .extract();

        assertThat(response.statusCode()).isEqualTo(HttpStatus.FORBIDDEN.value());
    }

    @Test
    void refresh_쿠키가_없으면_401을_응답한다() {
        final ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .post(prefixUrl + "/admin/auth/refresh")
                .then().log().all()
                .extract();

        assertThat(response.statusCode()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
    }

    @Test
    void 로그아웃은_인증_쿠키를_만료시킨다() {
        final ExtractableResponse<Response> response = RestAssured.given().log().all()
                .cookie(AuthCookieFactory.ADMIN_ACCESS_TOKEN_COOKIE, accessTokenOf(admin))
                .header("Origin", ALLOWED_ORIGIN)
                .when()
                .post(prefixUrl + "/admin/auth/logout")
                .then().log().all()
                .extract();

        assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(response.detailedCookie(AuthCookieFactory.ADMIN_ACCESS_TOKEN_COOKIE).getMaxAge()).isZero();
        assertThat(response.detailedCookie(AuthCookieFactory.ADMIN_REFRESH_TOKEN_COOKIE).getMaxAge()).isZero();
    }

    @Test
    void 토큰이_없어도_로그아웃은_쿠키를_만료시킨다() {
        final ExtractableResponse<Response> response = RestAssured.given().log().all()
                .header("Origin", ALLOWED_ORIGIN)
                .when()
                .post(prefixUrl + "/admin/auth/logout")
                .then().log().all()
                .extract();

        assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
        assertThat(response.detailedCookie(AuthCookieFactory.ADMIN_ACCESS_TOKEN_COOKIE).getMaxAge()).isZero();
    }

    @Test
    void 로그인은_사용자_쿠키를_건드리지_않는다() {
        stubIssuedTokens(admin);

        final ExtractableResponse<Response> response = RestAssured.given().log().all()
                .contentType(ContentType.JSON)
                .body("{\"loginId\":\"" + admin.getLoginId() + "\",\"password\":\"" + RAW_PASSWORD + "\"}")
                .when()
                .post(prefixUrl + "/admin/auth/login")
                .then().log().all()
                .extract();

        assertThat(response.cookies()).doesNotContainKeys(
                AuthCookieFactory.ACCESS_TOKEN_COOKIE,
                AuthCookieFactory.REFRESH_TOKEN_COOKIE);
    }

    @Test
    void 사용자_쿠키만으로는_관리자_API를_쓸_수_없다() {
        final ExtractableResponse<Response> response = RestAssured.given().log().all()
                .cookie(AuthCookieFactory.ACCESS_TOKEN_COOKIE, accessTokenOf(admin))
                .when()
                .get(prefixUrl + "/admin/me")
                .then().log().all()
                .extract();

        assertThat(response.statusCode()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
    }
}
