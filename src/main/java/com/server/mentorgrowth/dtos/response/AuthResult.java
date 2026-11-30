package com.server.mentorgrowth.dtos.response;

import lombok.Builder;

@Builder
public record AuthResult(
        AuthResponse user,
        String accessToken,
        String refreshToken
) {}