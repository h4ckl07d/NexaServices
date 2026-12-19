package com.nexaservices.auth;

import com.nexaservices.auth.dto.LoginRequest;
import com.nexaservices.auth.dto.RegisterRequest;
import com.nexaservices.exception.ResourceNotFoundException;
import com.nexaservices.user.Role;
import com.nexaservices.user.RoleRepository;
import com.nexaservices.user.User;
import com.nexaservices.user.UserRepository;
import com.nexaservices.user.dto.UserProfileResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository, RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public UserProfileResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new EmailAlreadyExistsException();
        }

        Role customerRole = roleRepository.findByName("CUSTOMER")
                .orElseThrow(() -> new IllegalStateException("Required CUSTOMER role is missing"));
        User user = new User(normalizedEmail, passwordEncoder.encode(request.password()),
                request.firstName().trim(), request.lastName().trim(), normalizePhone(request.phone()));
        user.addRole(customerRole);
        return UserProfileResponse.from(userRepository.saveAndFlush(user));
    }

    public Authentication authenticate(LoginRequest request) {
        return authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                normalizeEmail(request.email()), request.password()));
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", userId));
        return UserProfileResponse.from(user);
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizePhone(String phone) {
        return phone == null || phone.isBlank() ? null : phone.trim();
    }
}
