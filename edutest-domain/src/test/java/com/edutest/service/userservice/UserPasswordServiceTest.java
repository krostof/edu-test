package com.edutest.service.userservice;

import com.edutest.domain.user.User;
import com.edutest.domain.user.UserRole;
import com.edutest.persistance.entity.group.StudentGroupEntity;
import com.edutest.persistance.entity.user.UserEntity;
import com.edutest.persistance.entity.user.UserEntityRole;
import com.edutest.persistance.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserPasswordServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserPasswordService userPasswordService;

    private UserEntity teacherEntity;
    private UserEntity studentEntity;
    private UserEntity adminEntity;
    private User teacherUser;
    private User studentUser;
    private User adminUser;
    private StudentGroupEntity groupEntity;

    @BeforeEach
    void setUp() {
        teacherEntity = new UserEntity();
        teacherEntity.setId(1L);
        teacherEntity.setUsername("teacher1");
        teacherEntity.setEmail("teacher@test.com");
        teacherEntity.setPassword("encodedPassword");
        teacherEntity.setFirstName("John");
        teacherEntity.setLastName("Teacher");
        teacherEntity.setRole(UserEntityRole.TEACHER);
        teacherEntity.setIsActive(true);

        studentEntity = new UserEntity();
        studentEntity.setId(2L);
        studentEntity.setUsername("student1");
        studentEntity.setEmail("student@test.com");
        studentEntity.setPassword("encodedPassword");
        studentEntity.setFirstName("Jane");
        studentEntity.setLastName("Student");
        studentEntity.setRole(UserEntityRole.STUDENT);
        studentEntity.setIsActive(true);

        adminEntity = new UserEntity();
        adminEntity.setId(3L);
        adminEntity.setUsername("admin1");
        adminEntity.setEmail("admin@test.com");
        adminEntity.setPassword("encodedPassword");
        adminEntity.setFirstName("Admin");
        adminEntity.setLastName("User");
        adminEntity.setRole(UserEntityRole.ADMIN);
        adminEntity.setIsActive(true);

        teacherUser = User.builder()
                .username("teacher1")
                .email("teacher@test.com")
                .firstName("John")
                .lastName("Teacher")
                .roles(Set.of(UserRole.TEACHER))
                .isActive(true)
                .build();

        studentUser = User.builder()
                .username("student1")
                .email("student@test.com")
                .firstName("Jane")
                .lastName("Student")
                .roles(Set.of(UserRole.STUDENT))
                .isActive(true)
                .build();

        adminUser = User.builder()
                .username("admin1")
                .email("admin@test.com")
                .firstName("Admin")
                .lastName("User")
                .roles(Set.of(UserRole.ADMIN))
                .isActive(true)
                .build();

        groupEntity = new StudentGroupEntity();
        groupEntity.setId(10L);
        groupEntity.setName("Group A");
    }

    @Nested
    @DisplayName("validatePassword tests")
    class ValidatePasswordTests {

        @Test
        @DisplayName("Should accept valid password")
        void shouldAcceptValidPassword() {
            // When
            boolean result = userPasswordService.validatePassword("Password1!");

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should reject password shorter than 8 characters")
        void shouldRejectShortPassword() {
            // When/Then
            assertThatThrownBy(() -> userPasswordService.validatePassword("Pass1!"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("at least 8 characters");
        }

        @Test
        @DisplayName("Should reject password without uppercase letter")
        void shouldRejectPasswordWithoutUppercase() {
            // When/Then
            assertThatThrownBy(() -> userPasswordService.validatePassword("password1!"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("uppercase letter");
        }

        @Test
        @DisplayName("Should reject password without lowercase letter")
        void shouldRejectPasswordWithoutLowercase() {
            // When/Then
            assertThatThrownBy(() -> userPasswordService.validatePassword("PASSWORD1!"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("lowercase letter");
        }

        @Test
        @DisplayName("Should reject password without digit")
        void shouldRejectPasswordWithoutDigit() {
            // When/Then
            assertThatThrownBy(() -> userPasswordService.validatePassword("Password!"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("digit");
        }

        @Test
        @DisplayName("Should reject password without special character")
        void shouldRejectPasswordWithoutSpecialChar() {
            // When/Then
            assertThatThrownBy(() -> userPasswordService.validatePassword("Password1"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("special character");
        }
    }

    @Nested
    @DisplayName("changePassword tests")
    class ChangePasswordTests {

        @Test
        @DisplayName("Should change password successfully")
        void shouldChangePasswordSuccessfully() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(passwordEncoder.matches("currentPassword", "encodedPassword")).thenReturn(true);
            when(passwordEncoder.encode("NewPassword1!")).thenReturn("newEncodedPassword");
            when(userRepository.save(any(UserEntity.class))).thenReturn(teacherEntity);

            // When
            userPasswordService.changePassword(1L, "currentPassword", "NewPassword1!");

            // Then
            verify(userRepository).save(argThat(user -> user.getPassword().equals("newEncodedPassword")));
        }

        @Test
        @DisplayName("Should throw exception when current password is incorrect")
        void shouldThrowExceptionWhenCurrentPasswordIncorrect() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(passwordEncoder.matches("wrongPassword", "encodedPassword")).thenReturn(false);

            // When/Then
            assertThatThrownBy(() -> userPasswordService.changePassword(1L, "wrongPassword", "NewPassword1!"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Current password is incorrect");
        }

        @Test
        @DisplayName("Should throw exception when new password is invalid")
        void shouldThrowExceptionWhenNewPasswordInvalid() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(passwordEncoder.matches("currentPassword", "encodedPassword")).thenReturn(true);

            // When/Then
            assertThatThrownBy(() -> userPasswordService.changePassword(1L, "currentPassword", "weak"))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Should throw exception when user not found")
        void shouldThrowExceptionWhenUserNotFoundForPasswordChange() {
            // Given
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> userPasswordService.changePassword(999L, "current", "NewPassword1!"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("User not found");
        }
    }
}
