
package com.server.mentorgrowth.services;

import com.server.mentorgrowth.utils.JwtProperties;
import com.server.mentorgrowth.dtos.requests.LoginRequest;
import com.server.mentorgrowth.dtos.requests.RegisterRequest;
import com.server.mentorgrowth.dtos.response.AuthResult;
import com.server.mentorgrowth.dtos.response.UserAuthResponse;
import com.server.mentorgrowth.entities.User;
import com.server.mentorgrowth.enums.Role;
import com.server.mentorgrowth.exceptions.InvalidCredentialsException;
import com.server.mentorgrowth.exceptions.InvalidRoleException;
import com.server.mentorgrowth.exceptions.UserAlreadyExistException;
import com.server.mentorgrowth.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    private static final long ACCESS_TTL = 43_200_000L;
    private static final long REFRESH_TTL = 604_800_000L;

    @Mock
    private UserServiceImpl userService;

    @Mock
    private JwtService jwtService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtProperties jwtProperties;

    @InjectMocks
    private AuthServiceImpl authServiceImpl;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId("7e5b7ff1-4445-4c67-9cdd-6297c4e4886e");
        user.setRole(Role.ROLE_MENTOR);
        user.setEmail("test@example.com");
        user.setPassword("encoded-password");

        lenient().when(jwtProperties.accessTokenTtlMs())
                .thenReturn(ACCESS_TTL);

        lenient().when(jwtProperties.refreshTokenTtlMs())
                .thenReturn(REFRESH_TTL);
    }

    private void mockTokenGeneration(User targetUser) {
        when(jwtService.generateAccessToken(targetUser, ACCESS_TTL))
                .thenReturn("access-token");

        when(jwtService.generateRefreshToken(targetUser, REFRESH_TTL))
                .thenReturn("refresh-token");
    }

    @Test
    void registerSuccessfully() {
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Adah");
        request.setLastName("Smith");
        request.setRole("MENTOR");
        request.setEmail("test@example.com");
        request.setPassword("Password123@");

        when(userRepository.existsByEmail(request.getEmail()))
                .thenReturn(false);

        when(passwordEncoder.encode(request.getPassword()))
                .thenReturn("encoded-password");

        when(userRepository.save(any(User.class)))
                .thenReturn(user);

        mockTokenGeneration(user);

        AuthResult result = authServiceImpl.register(request);

        assertNotNull(result);
        assertEquals("access-token", result.accessToken());
        assertEquals("refresh-token", result.refreshToken());

        UserAuthResponse response = result.user();

        assertNotNull(response);
        assertEquals(user.getId(), response.id());
        assertEquals(user.getEmail(), response.email());

        verify(userRepository).save(any(User.class));

        verify(jwtService).generateAccessToken(user, ACCESS_TTL);
        verify(jwtService).generateRefreshToken(user, REFRESH_TTL);
    }

    @Test
    void registerExists() {
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Adah");
        request.setLastName("Smith");
        request.setRole("MENTOR");
        request.setEmail("test@example.com");
        request.setPassword("Password12_");

        when(userRepository.existsByEmail(request.getEmail()))
                .thenReturn(true);

        assertThrows(
                UserAlreadyExistException.class,
                () -> authServiceImpl.register(request)
        );

        verify(userRepository, never()).save(any());
        verify(jwtService, never())
                .generateAccessToken(any(), anyLong());
    }

    @Test
    void registerShouldRejectAdministratorSelfRegistration() {
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Admin");
        request.setLastName("User");
        request.setRole("ADMIN");
        request.setEmail("admin@example.com");
        request.setPassword("Password123@");

        assertThrows(
                InvalidRoleException.class,
                () -> authServiceImpl.register(request)
        );

        verify(userRepository, never()).save(any());
        verify(jwtService, never())
                .generateAccessToken(any(), anyLong());
    }

    @Test
    void loginShouldAuthenticateSuccessfully() {
        LoginRequest request = new LoginRequest();
        request.setEmail("test@example.com");
        request.setPassword("password");

        when(userService.findByEmail(request.getEmail()))
                .thenReturn(user);

        when(passwordEncoder.matches("password", user.getPassword()))
                .thenReturn(true);

        mockTokenGeneration(user);

        AuthResult result = authServiceImpl.login(request);

        assertNotNull(result);
        assertEquals("access-token", result.accessToken());
        assertEquals("refresh-token", result.refreshToken());

        assertNotNull(result.user());
        assertEquals(user.getId(), result.user().id());
        assertEquals(user.getEmail(), result.user().email());

        verify(jwtService).generateAccessToken(user, ACCESS_TTL);
        verify(jwtService).generateRefreshToken(user, REFRESH_TTL);
    }

    @Test
    void loginShouldRejectInvalidPassword() {
        LoginRequest request = new LoginRequest();
        request.setEmail("test@example.com");
        request.setPassword("wrong-password");

        when(userService.findByEmail(request.getEmail()))
                .thenReturn(user);

        when(passwordEncoder.matches(
                "wrong-password",
                user.getPassword()
        )).thenReturn(false);

        assertThrows(
                InvalidCredentialsException.class,
                () -> authServiceImpl.login(request)
        );

        verify(jwtService, never())
                .generateAccessToken(any(), anyLong());

        verify(jwtService, never())
                .generateRefreshToken(any(), anyLong());
    }

    @Test
    void loginShouldRejectUnknownUser() {
        LoginRequest request = new LoginRequest();
        request.setEmail("unknown@example.com");
        request.setPassword("password");

        when(userService.findByEmail(request.getEmail()))
                .thenThrow(new RuntimeException("User not found"));

        assertThrows(
                RuntimeException.class,
                () -> authServiceImpl.login(request)
        );

        verify(jwtService, never())
                .generateAccessToken(any(), anyLong());
    }

    @Test
    void googleLoginShouldCreateUserAndReturnTokens() {
        User savedUser = new User();
        savedUser.setId("25e6f3e4-8afb-4469-8917-fedbdb5bad18");
        savedUser.setEmail("google@example.com");
        savedUser.setRole(Role.ROLE_MENTEE);

        // Assumes googleLogin checks the repository before creating a user.
        when(userRepository.findByEmail("google@example.com"))
                .thenReturn(Optional.empty());

        when(passwordEncoder.encode(anyString()))
                .thenReturn("encoded-random-password");

        when(userRepository.save(any(User.class)))
                .thenReturn(savedUser);

        mockTokenGeneration(savedUser);

        AuthResult result = authServiceImpl.googleLogin(
                "google@example.com",
                "John Doe"
        );

        assertNotNull(result);
        assertEquals("access-token", result.accessToken());
        assertEquals("refresh-token", result.refreshToken());

        assertEquals(
                "25e6f3e4-8afb-4469-8917-fedbdb5bad18",
                result.user().id()
        );

        assertEquals("google@example.com", result.user().email());

        verify(userRepository).save(any(User.class));
        verify(jwtService).generateAccessToken(savedUser, ACCESS_TTL);
        verify(jwtService).generateRefreshToken(savedUser, REFRESH_TTL);
    }
}
