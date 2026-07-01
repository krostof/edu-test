package com.edutest.webserver.api.controller;

import com.edutest.api.AuthenticationApi;
import com.edutest.api.model.ActivateAccountRequest;
import com.edutest.api.model.ForgotPasswordRequest;
import com.edutest.api.model.LoginRequest;
import com.edutest.api.model.LoginResponse;
import com.edutest.api.model.LogoutRequest;
import com.edutest.api.model.MessageResponse;
import com.edutest.api.model.RefreshTokenRequest;
import com.edutest.api.model.RegisterRequest;
import com.edutest.api.model.RegisterResponse;
import com.edutest.api.model.ResetPasswordRequest;
import com.edutest.api.model.TokenValidationResponse;
import com.edutest.api.model.UserProfile;
import com.edutest.api.model.UserRole;
import com.edutest.api.model.UserSecurity;
import com.edutest.commons.security.JwtTokenProvider;
import com.edutest.persistence.entity.auth.RefreshTokenEntity;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.entity.user.UserEntityRole;
import com.edutest.persistence.repository.UserRepository;
import com.edutest.service.auth.AccountActivationService;
import com.edutest.service.auth.PasswordResetService;
import com.edutest.service.auth.RefreshTokenService;
import com.edutest.service.security.LoginAndRegisterFacade;
import com.edutest.service.security.UserProfileMapper;
import com.edutest.util.UserMapper;
import com.edutest.webserver.ratelimit.RateLimitService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@Slf4j
@RestController
@RequestMapping("/api")
public class AuthController implements AuthenticationApi {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final LoginAndRegisterFacade loginAndRegisterFacade;
    private final UserRepository userRepository;
    private final UserProfileMapper userProfileMapper;
    private final RefreshTokenService refreshTokenService;
    private final UserMapper userMapper;
    private final PasswordResetService passwordResetService;
    private final AccountActivationService accountActivationService;
    private final RateLimitService rateLimitService;

    @Value("${app.jwtExpirationMs:86400000}")
    private long jwtExpirationMs;

    public AuthController(
            AuthenticationManager authenticationManager,
            JwtTokenProvider tokenProvider,
            LoginAndRegisterFacade loginAndRegisterFacade,
            UserRepository userRepository,
            @Qualifier("securityUserProfileMapper") UserProfileMapper userProfileMapper,
            RefreshTokenService refreshTokenService,
            UserMapper userMapper,
            PasswordResetService passwordResetService,
            AccountActivationService accountActivationService,
            RateLimitService rateLimitService) {
        this.authenticationManager = authenticationManager;
        this.tokenProvider = tokenProvider;
        this.loginAndRegisterFacade = loginAndRegisterFacade;
        this.userRepository = userRepository;
        this.userProfileMapper = userProfileMapper;
        this.refreshTokenService = refreshTokenService;
        this.userMapper = userMapper;
        this.passwordResetService = passwordResetService;
        this.accountActivationService = accountActivationService;
        this.rateLimitService = rateLimitService;
    }

    @Override
    public ResponseEntity<LoginResponse> login(LoginRequest loginRequest) {
        log.info("Login attempt for username: {}", loginRequest.getUsername());

        RateLimitService.ConsumeResult limit =
                rateLimitService.tryConsume("login", "account:" + loginRequest.getUsername());
        if (!limit.allowed()) {
            return ResponseEntity.status(429)
                    .header("Retry-After", String.valueOf(limit.retryAfterSeconds()))
                    .build();
        }

        Optional<UserEntity> byUsername = userRepository.findByUsername(loginRequest.getUsername());

        if (byUsername.isEmpty()) {
            log.info("Username not found for username: {}", loginRequest.getUsername());
            return ResponseEntity.status(401).build();
        }

        try {
            UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                    loginRequest.getUsername(),
                    loginRequest.getPassword()
            );

            Authentication authentication = authenticationManager.authenticate(authToken);
            log.info("Authentication successful for user: {}", loginRequest.getUsername());

            String jwt = tokenProvider.generateJwtToken(authentication);

            UserEntity user = byUsername.get();
            RefreshTokenEntity refreshToken = refreshTokenService.createRefreshToken(user);

            UserProfile userProfile = userMapper.toUserProfile(user);

            LoginResponse response = new LoginResponse()
                    .accessToken(jwt)
                    .refreshToken(refreshToken.getToken())
                    .tokenType("Bearer")
                    .expiresIn(jwtExpirationMs / 1000)
                    .user(userProfile);

            return ResponseEntity.ok(response);
        } catch (AuthenticationException e) {
            log.warn("Authentication failed for username: {} - {}", loginRequest.getUsername(), e.getMessage());
            return ResponseEntity.status(401).build();
        }
    }

    @Override
    public ResponseEntity<LoginResponse> refreshToken(RefreshTokenRequest refreshTokenRequest) {
        log.info("Refresh token request received");

        String requestRefreshToken = refreshTokenRequest.getRefreshToken();

        return refreshTokenService.findByToken(requestRefreshToken)
                .map(refreshTokenService::verifyExpiration)
                .map(RefreshTokenEntity::getUser)
                .map(user -> {
                    String jwt = tokenProvider.generateJwtToken(user.getUsername());

                    RefreshTokenEntity newRefreshToken = refreshTokenService.createRefreshToken(user);
                    UserProfile userProfile = userMapper.toUserProfile(user);

                    LoginResponse response = new LoginResponse()
                            .accessToken(jwt)
                            .refreshToken(newRefreshToken.getToken())
                            .tokenType("Bearer")
                            .expiresIn(jwtExpirationMs / 1000)
                            .user(userProfile);

                    log.info("Token refreshed for user: {}", user.getUsername());
                    return ResponseEntity.ok(response);
                })
                .orElseGet(() -> {
                    log.warn("Invalid refresh token");
                    return ResponseEntity.status(401).build();
                });
    }

    @Override
    public ResponseEntity<RegisterResponse> register(RegisterRequest registerRequest) {
        UserSecurity user = loginAndRegisterFacade.registerUser(
                LoginAndRegisterFacade.RegisterRequest.builder()
                        .username(registerRequest.getUsername())
                        .email(registerRequest.getEmail())
                        .password(registerRequest.getPassword())
                        .firstName(registerRequest.getFirstName())
                        .lastName(registerRequest.getLastName())
                        .role(toUserEntityRole(registerRequest.getRole()))
                        .studentNumber(registerRequest.getStudentNumber())
                        .build()
        );

        UserProfile userProfile = userProfileMapper.toUserProfile(user);
        RegisterResponse response = new RegisterResponse()
                .message("User registered successfully")
                .user(userProfile);
        return ResponseEntity.ok(response);
    }

    @Override
    public ResponseEntity<MessageResponse> forgotPassword(ForgotPasswordRequest forgotPasswordRequest) {
        passwordResetService.requestReset(forgotPasswordRequest.getEmail());
        return ResponseEntity.ok(new MessageResponse()
                .message("Jeśli podany adres jest zarejestrowany, wysłaliśmy link do resetu hasła."));
    }

    @Override
    public ResponseEntity<TokenValidationResponse> validateResetToken(String token) {
        boolean valid = passwordResetService.isTokenValid(token);
        return ResponseEntity.ok(new TokenValidationResponse().valid(valid));
    }

    @Override
    public ResponseEntity<MessageResponse> resetPassword(ResetPasswordRequest resetPasswordRequest) {
        passwordResetService.completeReset(resetPasswordRequest.getToken(), resetPasswordRequest.getNewPassword());
        return ResponseEntity.ok(new MessageResponse().message("Hasło zostało zmienione."));
    }

    @Override
    public ResponseEntity<MessageResponse> activateAccount(ActivateAccountRequest activateAccountRequest) {
        accountActivationService.completeActivation(
                activateAccountRequest.getToken(), activateAccountRequest.getNewPassword());
        return ResponseEntity.ok(new MessageResponse().message("Konto zostało aktywowane."));
    }

    @Override
    public ResponseEntity<TokenValidationResponse> validateActivationToken(String token) {
        boolean valid = accountActivationService.isTokenValid(token);
        return ResponseEntity.ok(new TokenValidationResponse().valid(valid));
    }

    @Override
    public ResponseEntity<MessageResponse> logout(LogoutRequest logoutRequest) {
        if (logoutRequest != null && logoutRequest.getRefreshToken() != null) {
            refreshTokenService.revokeToken(logoutRequest.getRefreshToken());
        }
        return ResponseEntity.ok(new MessageResponse().message("Logged out successfully"));
    }

    private UserEntityRole toUserEntityRole(UserRole userRole) {
        if (userRole == null) {
            return UserEntityRole.STUDENT;
        }
        return switch (userRole) {
            case STUDENT -> UserEntityRole.STUDENT;
            case TEACHER -> UserEntityRole.TEACHER;
            case ADMIN -> UserEntityRole.ADMIN;
        };
    }
}
