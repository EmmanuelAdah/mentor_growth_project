package com.server.mentorgrowth.dtos.response;

import lombok.Builder;

@Builder
public record AuthResponse(
        String id,
        String email,
        String name,
        String role
) { }
