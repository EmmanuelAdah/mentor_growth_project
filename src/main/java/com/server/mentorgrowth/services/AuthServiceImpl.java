package com.server.mentorgrowth.services;

import com.server.mentorgrowth.dtos.requests.LoginRequest;
import com.server.mentorgrowth.dtos.requests.RegisterRequest;
import com.server.mentorgrowth.dtos.response.AuthResult;
import com.server.mentorgrowth.dtos.response.UserAuthResponse;
import com.server.mentorgrowth.exceptions.InvalidCredentialsException;
import com.server.mentorgrowth.exceptions.UserAlreadyExistException;
import com.server.mentorgrowth.entities.Mentee;
import com.server.mentorgrowth.enums.Role;
import com.server.mentorgrowth.entities.User;
import com.server.mentorgrowth.repositories.UserRepository;
import com.server.mentorgrowth.services.interfaces.AuthService;
import com.server.mentorgrowth.utils.JwtProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.UUID;
import static com.server.mentorgrowth.utils.Mapper.map;
import static com.server.mentorgrowth.utils.Mapper.validateFields;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final UserServiceImpl userService;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final JwtProperties jwtProperties;

    @Override
    public AuthResult register(RegisterRequest request) {

        validateFields(request);

        request.setPassword(Objects.requireNonNull(passwordEncoder.encode(request.getPassword())));

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistException("User already exists");
        }
        User user = userRepository.save(map(request));

        return AuthResult.builder()
                .user(response(user))
                .accessToken(jwtService.generateAccessToken(user, jwtProperties.accessTokenTtlMs()))
                .refreshToken(jwtService.generateRefreshToken(user, jwtProperties.refreshTokenTtlMs()))
                .build();
    }

    @Override
    public AuthResult login(LoginRequest request) {
        User user;
        try {
            user = userService.findByEmail(request.getEmail());
        } catch (com.server.mentorgrowth.exceptions.UserNotFoundException ex) {
            throw new InvalidCredentialsException("Invalid email or password");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException("Invalid email or password");
        }

        return AuthResult.builder()
                .user(response(user))
                .accessToken(jwtService.generateAccessToken(user, jwtProperties.accessTokenTtlMs()))
                .refreshToken(jwtService.generateRefreshToken(user, jwtProperties.refreshTokenTtlMs()))
                .build();
    }

    private UserAuthResponse response(User user) {

        return UserAuthResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .name(user.getFirstName() + " " + user.getLastName())
                .role(user.getRole().name()
                        .split("_")[1]
                        .toLowerCase())
                .build();
    }

    @Override
    public AuthResult googleLogin(String email, String name) {
        String[] names = Objects.requireNonNull(name).trim().split("\\s+", 2);
        String firstName = names[0];
        String lastName = names.length > 1 ? names[1] : "";
        log.info("Google login from email: {} and name: {} {}", email, firstName, lastName);

        User user = userRepository.findByEmail(email).orElseGet(() -> {
            Mentee mentee = new Mentee();
            mentee.setEmail(email.trim().toLowerCase());
            mentee.setFirstName(firstName.toUpperCase());
            mentee.setLastName(lastName.toUpperCase());
            mentee.setRole(Role.ROLE_MENTEE);
            mentee.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
            mentee.setIsApproved(true);
            return userRepository.save(mentee);
        });

        return AuthResult.builder()
                .user(response(user))
                .accessToken(jwtService.generateAccessToken(user, jwtProperties.accessTokenTtlMs()))
                .refreshToken(jwtService.generateRefreshToken(user, jwtProperties.refreshTokenTtlMs()))
                .build();
    }
}
