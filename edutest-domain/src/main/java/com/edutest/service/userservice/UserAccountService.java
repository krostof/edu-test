package com.edutest.service.userservice;

import com.edutest.api.model.UserProfile;
import com.edutest.persistance.entity.user.UserEntity;
import com.edutest.persistance.repository.UserRepository;
import com.edutest.util.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class UserAccountService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public void lockUserAccount(Long userId, String reason) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setIsActive(false);
            userRepository.save(user);
            log.info("User account with ID {} has been locked. Reason: {}", userId, reason);
        });
    }

    public void unlockUserAccount(Long userId) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setIsActive(true);
            userRepository.save(user);
            log.info("User account with ID {} has been unlocked.", userId);
        });
    }

    public UserProfile updateUserProfile(Long userId, String firstName, String lastName, String email) {
        log.info("Updating profile for userId={}", userId);

        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));

        if (email != null && !email.equals(user.getEmail())) {
            if (userRepository.existsByEmail(email)) {
                throw new IllegalArgumentException("Email already in use: " + email);
            }
            user.setEmail(email);
        }

        if (firstName != null) {
            user.setFirstName(firstName);
        }

        if (lastName != null) {
            user.setLastName(lastName);
        }

        UserEntity saved = userRepository.save(user);
        log.info("Profile updated for userId={}", userId);

        return userMapper.toUserProfile(saved);
    }
}
