package com.shopsphere.user;

import com.shopsphere.user.dto.AuthResponse;
import com.shopsphere.user.dto.LoginRequest;
import com.shopsphere.user.dto.RegisterRequest;
import com.shopsphere.user.entity.Role;
import com.shopsphere.user.entity.User;
import com.shopsphere.user.exception.DuplicateEmailException;
import com.shopsphere.user.exception.InvalidCredentialsException;
import com.shopsphere.user.repository.UserRepository;
import com.shopsphere.user.security.JwtService;
import com.shopsphere.user.service.impl.UserServiceImpl;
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
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        jwtService = new JwtService("TestSecretKeyForShopSphereUserServiceAtLeast32BytesLong", 3600000L);
        userService = new UserServiceImpl(userRepository, passwordEncoder, jwtService);
    }

    @Test
    void registerHashesPasswordAndAssignsCustomerRole() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Aarav Sharma");
        req.setEmail("Aarav@Example.com");
        req.setPassword("SecurePass123!");
        req.setPhone("9876543210");

        when(userRepository.existsByEmailIgnoreCase("aarav@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        AuthResponse res = userService.register(req);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertNotEquals("SecurePass123!", saved.getPassword());
        assertTrue(passwordEncoder.matches("SecurePass123!", saved.getPassword()));
        assertEquals(Role.CUSTOMER, saved.getRole());
        assertNotNull(res.getToken());
        assertEquals("aarav@example.com", res.getUser().getEmail());
    }

    @Test
    void registerRejectsDuplicateEmail() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Aarav Sharma");
        req.setEmail("aarav@example.com");
        req.setPassword("SecurePass123!");

        when(userRepository.existsByEmailIgnoreCase("aarav@example.com")).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> userService.register(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginSuccessReturnsJwt() {
        User existing = new User();
        existing.setId(1L);
        existing.setFullName("Aarav Sharma");
        existing.setEmail("aarav@example.com");
        existing.setPassword(passwordEncoder.encode("SecurePass123!"));
        existing.setRole(Role.CUSTOMER);

        when(userRepository.findByEmailIgnoreCase("aarav@example.com")).thenReturn(Optional.of(existing));

        LoginRequest req = new LoginRequest();
        req.setEmail("aarav@example.com");
        req.setPassword("SecurePass123!");

        AuthResponse res = userService.login(req);

        assertNotNull(res.getToken());
        assertEquals("aarav@example.com", jwtService.parseClaims(res.getToken()).getSubject());
    }

    @Test
    void loginRejectsWrongPassword() {
        User existing = new User();
        existing.setId(1L);
        existing.setEmail("aarav@example.com");
        existing.setPassword(passwordEncoder.encode("CorrectPassword"));
        existing.setRole(Role.CUSTOMER);

        when(userRepository.findByEmailIgnoreCase("aarav@example.com")).thenReturn(Optional.of(existing));

        LoginRequest req = new LoginRequest();
        req.setEmail("aarav@example.com");
        req.setPassword("WrongPassword");

        assertThrows(InvalidCredentialsException.class, () -> userService.login(req));
    }
}
