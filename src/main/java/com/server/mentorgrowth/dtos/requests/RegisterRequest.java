package com.server.mentorgrowth.dtos.requests;

import com.server.mentorgrowth.customAnnotations.ValidateEmail;
import com.server.mentorgrowth.customAnnotations.ValidateName;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequest {
    @NotBlank
    @ValidateName
    private String firstName;

    @NotBlank
    @ValidateName
    private String lastName;

    @NotBlank
    @ValidateEmail
    private String email;

    @NotBlank
    private String role;

    @NotBlank
    private String password;
}
