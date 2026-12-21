package com.trustlens.service;

import com.trustlens.dto.AuthRequest;
import com.trustlens.dto.AuthResponse;
import com.trustlens.dto.RegisterRequest;
import com.trustlens.entity.User;
import com.trustlens.exception.ConflictException;
import com.trustlens.exception.UnauthorizedException;
import com.trustlens.repository.UserRepository;
import com.trustlens.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    private PasswordEncoder passwordEncoder;
    private JwtUtil jwtUtil;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtUtil = new JwtUtil("UnitTestSecretKeyThatIsDefinitelyLongEnough32Bytes!", 3600000L);
        authService = new AuthService(userRepository, passwordEncoder, jwtUtil);
    }

    @Test
    void register_hashesPasswordAndReturnsJwt() {
        RegisterRequest req = new RegisterRequest("Asha Rao", "Asha@Example.com", "StrongPass123!");
        when(userRepository.existsByEmail("asha@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        AuthResponse res = authService.register(req);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertEquals("asha@example.com", saved.getEmail());
        assertNotEquals("StrongPass123!", saved.getPassword());
        assertTrue(passwordEncoder.matches("StrongPass123!", saved.getPassword()));
        assertNotNull(res.getToken());
        assertTrue(jwtUtil.validateToken(res.getToken()));
    }

    @Test
    void register_duplicateEmailThrowsConflict() {
        RegisterRequest req = new RegisterRequest("Asha Rao", "asha@example.com", "StrongPass123!");
        when(userRepository.existsByEmail("asha@example.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> authService.register(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    void login_validCredentialsReturnsToken() {
        User user = new User("Asha Rao", "asha@example.com", passwordEncoder.encode("StrongPass123!"));
        user.setId(1L);
        when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.of(user));

        AuthResponse res = authService.login(new AuthRequest("asha@example.com", "StrongPass123!"));

        assertEquals("asha@example.com", res.getEmail());
        assertEquals("asha@example.com", jwtUtil.extractEmail(res.getToken()));
    }

    @Test
    void login_wrongPasswordThrowsUnauthorized() {
        User user = new User("Asha Rao", "asha@example.com", passwordEncoder.encode("StrongPass123!"));
        when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.of(user));

        assertThrows(UnauthorizedException.class,
                () -> authService.login(new AuthRequest("asha@example.com", "WrongPassword")));
    }
}
