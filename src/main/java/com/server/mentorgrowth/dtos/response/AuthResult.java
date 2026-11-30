package com.server.mentorgrowth.dtos.response;

import lombok.Builder;

@Builder
public record AuthResult(
        UserAuthResponse user,
        String accessToken,
        String refreshToken
) {}