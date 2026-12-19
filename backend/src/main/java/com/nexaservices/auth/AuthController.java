package com.nexaservices.auth;

import com.nexaservices.auth.dto.LoginRequest;
import com.nexaservices.auth.dto.PasswordResetConfirmRequest;
import com.nexaservices.auth.dto.PasswordResetRequest;
import com.nexaservices.auth.dto.RegisterRequest;
import com.nexaservices.security.AppUserPrincipal;
import com.nexaservices.security.SessionAuthenticationService;
import com.nexaservices.user.dto.UserProfileResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String SESSION_COOKIE_NAME = "JSESSIONID";

    private final AuthService authService;
    private final PasswordResetService passwordResetService;
    private final SessionAuthenticationService sessionAuthenticationService;
    private final LogoutHandler logoutHandler;
    private final boolean secureSessionCookie;

    public AuthController(AuthService authService,
                          PasswordResetService passwordResetService,
                          SessionAuthenticationService sessionAuthenticationService,
                          LogoutHandler logoutHandler,
                          @Value("${server.servlet.session.cookie.secure:false}") boolean secureSessionCookie) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
        this.sessionAuthenticationService = sessionAuthenticationService;
        this.logoutHandler = logoutHandler;
        this.secureSessionCookie = secureSessionCookie;
    }

    @PostMapping("/register")
    public ResponseEntity<UserProfileResponse> register(@Valid @RequestBody RegisterRequest request,
                                                        HttpServletRequest servletRequest,
                                                        HttpServletResponse servletResponse) {
        UserProfileResponse profile = authService.register(request);
        Authentication authentication = authService.authenticate(new LoginRequest(request.email(), request.password()));
        sessionAuthenticationService.authenticate(authentication, servletRequest, servletResponse);
        return ResponseEntity.status(HttpStatus.CREATED).body(profile);
    }

    @PostMapping("/login")
    public UserProfileResponse login(@Valid @RequestBody LoginRequest request,
                                     HttpServletRequest servletRequest,
                                     HttpServletResponse servletResponse) {
        Authentication authentication = authService.authenticate(request);
        sessionAuthenticationService.authenticate(authentication, servletRequest, servletResponse);
        AppUserPrincipal principal = (AppUserPrincipal) authentication.getPrincipal();
        return authService.getProfile(principal.getId());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response,
                                       Authentication authentication) {
        logoutHandler.logout(request, response, authentication);
        ResponseCookie expiredSessionCookie = ResponseCookie.from(SESSION_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(secureSessionCookie)
                .sameSite("Strict")
                .path("/")
                .maxAge(Duration.ZERO)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, expiredSessionCookie.toString());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/password-reset/request")
    public ResponseEntity<Map<String, String>> requestPasswordReset(
            @Valid @RequestBody PasswordResetRequest request,
            HttpServletRequest servletRequest) {
        passwordResetService.requestReset(request.email(), servletRequest.getRemoteAddr());
        return ResponseEntity.accepted().body(Map.of(
                "message", "If an account matches, password reset instructions will be sent"));
    }

    @PostMapping("/password-reset/confirm")
    public ResponseEntity<Map<String, String>> confirmPasswordReset(
            @Valid @RequestBody PasswordResetConfirmRequest request,
            HttpServletRequest servletRequest) {
        passwordResetService.confirmReset(request.token(), request.newPassword(), servletRequest.getRemoteAddr());
        return ResponseEntity.ok(Map.of("message", "Password reset successful"));
    }
}
