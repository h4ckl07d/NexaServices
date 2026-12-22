package com.nexaservices.auth;

import com.nexaservices.config.AppProperties;
import com.nexaservices.user.User;
import com.nexaservices.user.UserRepository;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/**
 * Active lab implementation for scenario C. Token generation, hashing, expiry,
 * and delivery are identical to the shared base implementation. The only
 * difference is that reset tokens for an exact configured list of synthetic
 * accounts remain reusable; every other account keeps single-use behaviour.
 */
@Service
public class VulnerablePasswordResetService extends SecurePasswordResetService {

    public VulnerablePasswordResetService(UserRepository userRepository,
                                          PasswordResetTokenRepository tokenRepository,
                                          PasswordEncoder passwordEncoder,
                                          JavaMailSender mailSender,
                                          AppProperties appProperties,
                                          Clock clock) {
        super(userRepository, tokenRepository, passwordEncoder, mailSender, appProperties, clock);
    }

    @Override
    @Transactional
    public void confirmReset(String rawToken, String newPassword, String requestIp) {
        ParsedToken parsed = parse(rawToken);
        PasswordResetToken token = tokenRepository.findByIdForUpdate(parsed.id())
                .orElseThrow(InvalidPasswordResetTokenException::new);

        if (!isLabAccount(token.getUser())) {
            super.confirmReset(rawToken, newPassword, requestIp);
            return;
        }

        if (!token.getExpiresAt().isAfter(clock.instant())
                || !passwordEncoder.matches(parsed.secret(), token.getTokenHash())) {
            throw new InvalidPasswordResetTokenException();
        }

        User user = token.getUser();
        user.changePassword(passwordEncoder.encode(newPassword));
        tokenRepository.invalidateUnusedForUserExcept(user.getId(), token.getId());
    }

    private boolean isLabAccount(User user) {
        return appProperties.getLab().getResetAccountEmails().stream()
                .map(String::trim)
                .filter(email -> !email.isEmpty())
                .anyMatch(email -> email.equalsIgnoreCase(user.getEmail()));
    }
}
