package com.edutest.service.auth;

import com.edutest.persistence.entity.auth.PasswordResetTokenEntity;
import com.edutest.persistence.entity.auth.TokenType;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.repository.PasswordResetTokenJpaRepository;
import com.edutest.persistence.repository.UserRepository;
import com.edutest.service.email.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountActivationService {

    private final PasswordResetTokenJpaRepository tokenRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Value("${app.account-activation.token-validity-days:7}")
    private long validityDays;

    @Value("${app.frontend.base-url:http://localhost:4200}")
    private String frontendBaseUrl;

    @Transactional
    public void issueActivation(UserEntity user) {
        String token = UUID.randomUUID().toString().replace("-", "")
                + UUID.randomUUID().toString().replace("-", "");

        PasswordResetTokenEntity entity = PasswordResetTokenEntity.builder()
                .token(token)
                .user(user)
                .type(TokenType.ACTIVATION)
                .expiresAt(LocalDateTime.now().plusDays(validityDays))
                .build();
        tokenRepository.save(entity);

        String link = frontendBaseUrl + "/activate-account?token=" + token;
        String body = String.format("""
                Cześć %s,

                Twoje konto w EduTest zostało utworzone. Aby je aktywować i ustawić hasło,
                kliknij poniższy link (ważny %d dni):

                %s

                Jeśli nie spodziewałeś się tej wiadomości, zignoruj ją.

                EduTest
                """, user.getFirstName(), validityDays, link);

        emailService.send(user.getEmail(), "EduTest — aktywacja konta", body);
        log.info("Activation token issued for user {}", user.getId());
    }

    @Transactional(readOnly = true)
    public boolean isTokenValid(String token) {
        return tokenRepository.findByToken(token)
                .filter(t -> t.getType() == TokenType.ACTIVATION)
                .map(PasswordResetTokenEntity::isValid)
                .orElse(false);
    }

    @Transactional
    public void completeActivation(String token, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters");
        }

        PasswordResetTokenEntity entity = tokenRepository.findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Invalid activation token"));

        if (entity.getType() != TokenType.ACTIVATION) {
            throw new IllegalArgumentException("Invalid activation token");
        }
        if (!entity.isValid()) {
            throw new IllegalArgumentException(
                    entity.isUsed() ? "This activation link has already been used" : "Activation link expired");
        }

        UserEntity user = entity.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setIsActive(true);
        userRepository.save(user);

        entity.markUsed();
        tokenRepository.save(entity);

        log.info("Account activation completed for user {}", user.getId());
    }
}
