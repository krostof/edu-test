package com.edutest.service.auth;

import com.edutest.notification.EmailTemplateRepository;
import com.edutest.persistence.entity.auth.PasswordResetTokenEntity;
import com.edutest.persistence.entity.auth.TokenType;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.repository.PasswordResetTokenJpaRepository;
import com.edutest.persistence.repository.UserRepository;
import com.edutest.service.email.EmailService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountActivationServiceTest {

    @Mock private PasswordResetTokenJpaRepository tokenRepository;
    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private EmailService emailService;
    @Mock private EmailTemplateRepository emailTemplates;

    @InjectMocks private AccountActivationService service;

    private UserEntity user() {
        UserEntity u = new UserEntity();
        u.setId(1L);
        u.setEmail("jan@example.com");
        u.setFirstName("Jan");
        u.setIsActive(false);
        return u;
    }

    @Test
    void issueActivationCreatesActivationTokenAndSendsEmail() {
        ReflectionTestUtils.setField(service, "validityDays", 7L);
        ReflectionTestUtils.setField(service, "frontendBaseUrl", "http://localhost:4200");
        when(emailTemplates.subject("account-activation")).thenReturn("EduTest — aktywacja konta");
        when(emailTemplates.body("account-activation"))
                .thenReturn("Cześć {{firstName}}, kliknij {{link}} (ważny {{validityDays}} dni)");

        service.issueActivation(user());

        ArgumentCaptor<PasswordResetTokenEntity> captor = ArgumentCaptor.forClass(PasswordResetTokenEntity.class);
        verify(tokenRepository).save(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo(TokenType.ACTIVATION);
        verify(emailService).send(eq("jan@example.com"), anyString(), contains("/activate-account?token="));
    }

    @Test
    void isTokenValidFalseForResetType() {
        PasswordResetTokenEntity t = PasswordResetTokenEntity.builder()
                .token("abc").type(TokenType.RESET)
                .expiresAt(LocalDateTime.now().plusDays(1)).build();
        when(tokenRepository.findByToken("abc")).thenReturn(Optional.of(t));

        assertThat(service.isTokenValid("abc")).isFalse();
    }

    @Test
    void completeActivationSetsPasswordAndActivates() {
        UserEntity u = user();
        PasswordResetTokenEntity t = PasswordResetTokenEntity.builder()
                .token("abc").user(u).type(TokenType.ACTIVATION)
                .expiresAt(LocalDateTime.now().plusDays(1)).build();
        when(tokenRepository.findByToken("abc")).thenReturn(Optional.of(t));
        when(passwordEncoder.encode("Secret1!")).thenReturn("ENC");

        service.completeActivation("abc", "Secret1!");

        assertThat(u.getPassword()).isEqualTo("ENC");
        assertThat(u.getIsActive()).isTrue();
        assertThat(t.isUsed()).isTrue();
        verify(userRepository).save(u);
    }

    @Test
    void completeActivationRejectsShortPassword() {
        assertThatThrownBy(() -> service.completeActivation("abc", "123"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void completeActivationRejectsResetTypeToken() {
        PasswordResetTokenEntity t = PasswordResetTokenEntity.builder()
                .token("abc").type(TokenType.RESET)
                .expiresAt(LocalDateTime.now().plusDays(1)).build();
        when(tokenRepository.findByToken("abc")).thenReturn(Optional.of(t));

        assertThatThrownBy(() -> service.completeActivation("abc", "Secret1!"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
