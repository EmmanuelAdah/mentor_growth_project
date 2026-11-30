
package com.server.mentorgrowth.services;

import com.server.mentorgrowth.entities.User;
import com.server.mentorgrowth.utils.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class JwtService {

    private static final String ACCESS_TOKEN = "ACCESS";
    private static final String REFRESH_TOKEN = "REFRESH";
    private final JwtProperties jwtProperties;

    public String generateAccessToken(User user, long ttlMillis) {
        return generateToken(user, ttlMillis, ACCESS_TOKEN);
    }

    public String generateRefreshToken(User user, long ttlMillis) {
        return generateToken(user, ttlMillis, REFRESH_TOKEN);
    }

    private String generateToken(
            User user,
            long tokenTtlMillis,
            String tokenType
    ) {
        if (tokenTtlMillis <= 0) {
            throw new IllegalStateException(
                    "JWT token TTL must be positive"
            );
        }

        Date issuedAt = new Date();
        Date expiration = new Date(
                issuedAt.getTime() + tokenTtlMillis
        );

        List<String> roles = user.getAuthorities().stream()
                .map(authority ->
                        Objects.requireNonNull(authority.getAuthority())
                                .replace("ROLE_", "")
                )
                .toList();

        return Jwts.builder()
                .subject(user.getEmail())
                .claim("id", user.getId())
                .claim("roles", roles)
                .claim("tokenType", tokenType)
                .issuedAt(issuedAt)
                .expiration(expiration)
                .signWith(getSecretKey())
                .compact();
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public String extractUserId(String token) {
        return extractClaim(
                token,
                claims -> claims.get("id", String.class)
        );
    }

    public String extractTokenType(String token) {
        return extractClaim(
                token,
                claims -> claims.get("tokenType", String.class)
        );
    }

    public <T> T extractClaim(
            String token,
            Function<Claims, T> claimsResolver
    ) {
        Claims claims = extractClaims(token);
        return claimsResolver.apply(claims);
    }

    public Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSecretKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isAccessToken(String token) {
        return ACCESS_TOKEN.equals(extractTokenType(token));
    }

    public boolean isRefreshToken(String token) {
        return REFRESH_TOKEN.equals(extractTokenType(token));
    }

    public boolean isTokenValid(
            String token,
            UserDetails userDetails
    ) {
        return isValidForUser(token, userDetails, ACCESS_TOKEN);
    }

    public boolean isRefreshTokenValid(
            String token,
            UserDetails userDetails
    ) {
        return isValidForUser(token, userDetails, REFRESH_TOKEN);
    }

    private boolean isValidForUser(
            String token,
            UserDetails userDetails,
            String expectedTokenType
    ) {
        if (!(userDetails instanceof User user)) {
            return false;
        }

        Claims claims = extractClaims(token);

        String username = claims.getSubject();
        String userId = claims.get("id", String.class);
        String tokenType = claims.get("tokenType", String.class);

        return expectedTokenType.equals(tokenType)
                && userDetails.getUsername().equals(username)
                && user.getId().equals(userId);
    }

    public boolean isTokenExpired(String token) {
        try {
            return extractClaim(token, Claims::getExpiration)
                    .before(new Date());
        } catch (ExpiredJwtException ex) {
            return true;
        }
    }

    public SecretKey getSecretKey() {
        byte[] decodedKey = Decoders.BASE64URL.decode(jwtProperties.secret().key());

        return Keys.hmacShaKeyFor(decodedKey);
    }
}
