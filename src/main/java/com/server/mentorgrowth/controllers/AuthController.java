package com.server.mentorgrowth.controllers;

import com.server.mentorgrowth.dtos.requests.LoginRequest;
import com.server.mentorgrowth.dtos.requests.RegisterRequest;
import com.server.mentorgrowth.dtos.response.AuthResult;
import com.server.mentorgrowth.dtos.response.UserAuthResponse;
import com.server.mentorgrowth.exceptions.ServerConnectionException;
import com.server.mentorgrowth.services.AuthServiceImpl;
import com.server.mentorgrowth.utils.CookieUtils;
import com.server.mentorgrowth.utils.JwtProperties;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.util.Objects;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthServiceImpl authServiceImpl;
    private final JwtProperties jwtProperties;

    @PostMapping("/register")
    public ResponseEntity<UserAuthResponse> createUser(@Valid @RequestBody RegisterRequest request,
                                                       HttpServletResponse httpServletResponse) {
        AuthResult authResult = authServiceImpl.register(request);

        CookieUtils.setAuthCookies(httpServletResponse,
                authResult.accessToken(),
                authResult.refreshToken(),
                jwtProperties.accessTokenTtlMs(),
                jwtProperties.refreshTokenTtlMs()
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(authResult.user());
    }

    @PostMapping("/login")
    public ResponseEntity<UserAuthResponse> userLogin(@Valid @RequestBody LoginRequest request,
                                                      HttpServletResponse httpServletResponse) {
        AuthResult authResult = authServiceImpl.login(request);

        CookieUtils.setAuthCookies(httpServletResponse,
                authResult.accessToken(),
                authResult.refreshToken(),
                jwtProperties.accessTokenTtlMs(),
                jwtProperties.refreshTokenTtlMs()
        );

        return ResponseEntity.status(HttpStatus.OK).body(authResult.user());
    }

    @PostMapping("/login/google")
    public void googleLogin(HttpServletResponse response) {
        try {
            response.sendRedirect("/oauth2/authorization/google");
        } catch (IOException e) {
            throw new ServerConnectionException("An error occurred while trying to redirect to google");
        }
    }

    @GetMapping("/google/oauth2/authenticated")
    public ResponseEntity<UserAuthResponse> googleAuth(OAuth2AuthenticationToken authToken,
                                                       HttpServletResponse httpServletResponse) {
        OAuth2User oAuth2User = authToken.getPrincipal();
        String email = Objects.requireNonNull(oAuth2User).getAttribute("email");
        String name = Objects.requireNonNull(oAuth2User.getAttribute("name"));

        AuthResult authResult = authServiceImpl.googleLogin(email, name);

        CookieUtils.setAuthCookies(httpServletResponse,
                authResult.accessToken(),
                authResult.refreshToken(),
                jwtProperties.accessTokenTtlMs(),
                jwtProperties.refreshTokenTtlMs()
        );

        return ResponseEntity.status(HttpStatus.OK).body(authResult.user());
    }
}
