package com.nexaservices.auth;

import com.nexaservices.config.AppProperties;
import com.nexaservices.user.User;
import com.nexaservices.user.UserRepository;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

/**
 * Shared reset-flow implementation retained as a non-bean base class. Raw tokens
 * exist only in the outbound email and request memory.
 */
public class SecurePasswordResetService implements PasswordResetService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    protected final PasswordResetTokenRepository tokenRepository;
    protected final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    protected final AppProperties appProperties;
    protected final Clock clock;

    public SecurePasswordResetService(UserRepository userRepository,
                                      PasswordResetTokenRepository tokenRepository,
                                      PasswordEncoder passwordEncoder,
                                      JavaMailSender mailSender,
                                      AppProperties appProperties,
                                      Clock clock) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.appProperties = appProperties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void requestReset(String email, String requestIp) {
        userRepository.findByEmailIgnoreCase(AuthService.normalizeEmail(email)).ifPresent(user -> {
            tokenRepository.invalidateUnusedForUser(user.getId());
            UUID tokenId = UUID.randomUUID();
            String secret = newRawSecret();
            Instant expiresAt = clock.instant().plus(Duration.ofMinutes(
                    appProperties.getPasswordReset().getTokenExpiryMinutes()));
            PasswordResetToken token = new PasswordResetToken(tokenId, user,
                    passwordEncoder.encode(secret), expiresAt);
            tokenRepository.saveAndFlush(token);

            String rawToken = tokenId + "." + secret;
            try {
                mailSender.send(buildMessage(user, rawToken));
            } catch (MailException ex) {
                // Keep the response indistinguishable for existing and unknown accounts.
                token.markUsed();
                tokenRepository.save(token);
            }
        });
    }

    @Override
    @Transactional
    public void confirmReset(String rawToken, String newPassword, String requestIp) {
        ParsedToken parsed = parse(rawToken);
        PasswordResetToken token = tokenRepository.findByIdForUpdate(parsed.id())
                .orElseThrow(InvalidPasswordResetTokenException::new);

        if (token.isUsed() || !token.getExpiresAt().isAfter(clock.instant())
                || !passwordEncoder.matches(parsed.secret(), token.getTokenHash())) {
            throw new InvalidPasswordResetTokenException();
        }

        User user = token.getUser();
        user.changePassword(passwordEncoder.encode(newPassword));
        tokenRepository.invalidateUnusedForUser(user.getId());
    }

    private SimpleMailMessage buildMessage(User user, String rawToken) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(appProperties.getPasswordReset().getFromAddress());
        message.setTo(user.getEmail());
        message.setSubject("Nexa Services password reset");
        message.setText("A password reset was requested for your account. Use this link within "
                + appProperties.getPasswordReset().getTokenExpiryMinutes() + " minutes:\n\n"
                + appProperties.getBaseUrl().replaceAll("/+$", "")
                + "/reset-password?token=" + rawToken + "\n\nIf you did not request a reset, ignore this email.");
        return message;
    }

    private String newRawSecret() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    protected ParsedToken parse(String rawToken) {
        if (rawToken == null) {
            throw new InvalidPasswordResetTokenException();
        }
        String[] parts = rawToken.split("\\.", 2);
        if (parts.length != 2 || parts[1].isBlank()) {
            throw new InvalidPasswordResetTokenException();
        }
        try {
            return new ParsedToken(UUID.fromString(parts[0]), parts[1]);
        } catch (IllegalArgumentException ex) {
            throw new InvalidPasswordResetTokenException();
        }
    }

    protected record ParsedToken(UUID id, String secret) { }
}
