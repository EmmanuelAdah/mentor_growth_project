
package com.server.mentorgrowth.services;

import com.server.mentorgrowth.utils.JwtProperties;
import com.server.mentorgrowth.entities.User;
import com.server.mentorgrowth.enums.Role;
import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final long ACCESS_TTL = 43_200_000L;
    private static final long REFRESH_TTL = 604_800_000L;

    private JwtService jwtService;
    private User user;

    @BeforeEach
    void setUp() {
        String secret = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        "0123456789abcdef0123456789abcdef"
                                .getBytes(StandardCharsets.UTF_8)
                );

        JwtProperties properties = new JwtProperties(
                new JwtProperties.Secret(secret),
                ACCESS_TTL,
                REFRESH_TTL
        );

        jwtService = new JwtService(properties);

        user = new User();
        user.setId("user-123");
        user.setEmail("person@example.com");
        user.setRole(Role.ROLE_MENTEE);
    }

    @Test
    void generatedAccessTokenContainsAuthenticatedUserDetails() {
        String token = jwtService.generateAccessToken(
                user,
                ACCESS_TTL
        );

        assertNotNull(token);

        assertEquals("user-123", jwtService.extractUserId(token));
        assertEquals("person@example.com", jwtService.extractUsername(token));
        assertEquals("ACCESS", jwtService.extractTokenType(token));

        assertTrue(jwtService.isAccessToken(token));
        assertFalse(jwtService.isRefreshToken(token));
        assertTrue(jwtService.isTokenValid(token, user));
    }

    @Test
    void generatedRefreshTokenHasRefreshTokenType() {
        String token = jwtService.generateRefreshToken(
                user,
                REFRESH_TTL
        );

        assertNotNull(token);

        assertEquals("user-123", jwtService.extractUserId(token));
        assertEquals("person@example.com", jwtService.extractUsername(token));
        assertEquals("REFRESH", jwtService.extractTokenType(token));

        assertTrue(jwtService.isRefreshToken(token));
        assertFalse(jwtService.isAccessToken(token));

        assertTrue(jwtService.isRefreshTokenValid(token, user));
        assertFalse(jwtService.isTokenValid(token, user));
    }

    @Test
    void accessTokenCannotAuthenticateAnotherUserWithSameEmail() {
        String token = jwtService.generateAccessToken(
                user,
                ACCESS_TTL
        );

        User anotherUser = new User();
        anotherUser.setId("user-456");
        anotherUser.setEmail(user.getEmail());
        anotherUser.setRole(Role.ROLE_MENTEE);

        assertFalse(jwtService.isTokenValid(token, anotherUser));
    }

    @Test
    void refreshTokenCannotAuthenticateAnotherUser() {
        String token = jwtService.generateRefreshToken(
                user,
                REFRESH_TTL
        );

        User anotherUser = new User();
        anotherUser.setId("user-456");
        anotherUser.setEmail(user.getEmail());
        anotherUser.setRole(Role.ROLE_MENTEE);

        assertFalse(
                jwtService.isRefreshTokenValid(token, anotherUser)
        );
    }

    @Test
    void accessTokenCannotBeUsedAsRefreshToken() {
        String token = jwtService.generateAccessToken(
                user,
                ACCESS_TTL
        );

        assertFalse(
                jwtService.isRefreshTokenValid(token, user)
        );
    }

    @Test
    void refreshTokenCannotBeUsedAsAccessToken() {
        String token = jwtService.generateRefreshToken(
                user,
                REFRESH_TTL
        );

        assertFalse(jwtService.isTokenValid(token, user));
    }

    @Test
    void tokenGenerationShouldRejectNonPositiveTtl() {
        assertThrows(
                IllegalStateException.class,
                () -> jwtService.generateAccessToken(user, 0)
        );

        assertThrows(
                IllegalStateException.class,
                () -> jwtService.generateRefreshToken(user, -1)
        );
    }

    @Test
    void expiredTokenShouldBeRejected() {
        String token = jwtService.generateAccessToken(
                user,
                -1
        );

        assertThrows(
                ExpiredJwtException.class,
                () -> jwtService.isTokenValid(token, user)
        );
    }
}
