package com.finance.user.service;

import com.finance.user.dto.LoginRequest;
import com.finance.user.dto.LoginResponse;
import com.finance.user.dto.RegisterRequest;
import com.finance.user.entity.User;
import com.finance.user.enums.Role;
import com.finance.user.enums.UserStatus;
import com.finance.user.exception.ConflictException;
import com.finance.user.repository.UserRepository;
import com.finance.user.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtUtil jwtUtil;

    @InjectMocks UserService userService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = User.builder()
                .id(1L)
                .username("alice")
                .email("alice@example.com")
                .passwordHash("$2a$hashed")
                .role(Role.ANALYST)
                .status(UserStatus.ACTIVE)
                .build();
    }

    // ------------------------------------------------------------------
    // Registration
    // ------------------------------------------------------------------

    @Test
    void register_succeeds_for_new_user() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("alice");
        req.setEmail("alice@example.com");
        req.setPassword("secret123");
        req.setRole(Role.ANALYST);

        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("$2a$hashed");
        when(userRepository.save(any())).thenReturn(sampleUser);
        when(jwtUtil.generateToken(sampleUser)).thenReturn("jwt.token");
        when(jwtUtil.getExpirationSeconds()).thenReturn(86400L);

        LoginResponse response = userService.register(req);

        assertThat(response.getAccessToken()).isEqualTo("jwt.token");
        assertThat(response.getUser().getUsername()).isEqualTo("alice");
    }

    @Test
    void register_throws_conflict_when_username_taken() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("alice");
        req.setEmail("other@example.com");
        req.setPassword("secret123");
        req.setRole(Role.VIEWER);

        when(userRepository.existsByUsername("alice")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(req))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("alice");
    }

    // ------------------------------------------------------------------
    // Login
    // ------------------------------------------------------------------

    @Test
    void login_succeeds_with_correct_credentials() {
        LoginRequest req = new LoginRequest();
        req.setUsername("alice");
        req.setPassword("secret123");

        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("secret123", "$2a$hashed")).thenReturn(true);
        when(jwtUtil.generateToken(sampleUser)).thenReturn("jwt.token");
        when(jwtUtil.getExpirationSeconds()).thenReturn(86400L);

        LoginResponse response = userService.login(req);

        assertThat(response.getAccessToken()).isEqualTo("jwt.token");
    }

    @Test
    void login_throws_bad_credentials_for_wrong_password() {
        LoginRequest req = new LoginRequest();
        req.setUsername("alice");
        req.setPassword("wrong");

        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("wrong", "$2a$hashed")).thenReturn(false);

        assertThatThrownBy(() -> userService.login(req))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void login_throws_bad_credentials_for_unknown_user() {
        LoginRequest req = new LoginRequest();
        req.setUsername("ghost");
        req.setPassword("any");

        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.login(req))
                .isInstanceOf(BadCredentialsException.class);
    }
}
