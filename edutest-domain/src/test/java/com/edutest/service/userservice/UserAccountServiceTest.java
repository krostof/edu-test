package com.edutest.service.userservice;

import com.edutest.api.model.UserProfile;
import com.edutest.domain.user.User;
import com.edutest.domain.user.UserRole;
import com.edutest.persistence.entity.group.StudentGroupEntity;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.entity.user.UserEntityRole;
import com.edutest.persistence.repository.UserRepository;
import com.edutest.util.UserMapper;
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

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserAccountServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserAccountService userAccountService;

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
    @DisplayName("lockUserAccount and unlockUserAccount tests")
    class AccountLockingTests {

        @Test
        @DisplayName("Should lock user account")
        void shouldLockUserAccount() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(userRepository.save(any(UserEntity.class))).thenReturn(teacherEntity);

            // When
            userAccountService.lockUserAccount(1L, "Suspicious activity");

            // Then
            verify(userRepository).save(argThat(user -> !user.getIsActive()));
        }

        @Test
        @DisplayName("Should do nothing when user not found for locking")
        void shouldDoNothingWhenUserNotFoundForLocking() {
            // Given
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            // When
            userAccountService.lockUserAccount(999L, "Test");

            // Then
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should unlock user account")
        void shouldUnlockUserAccount() {
            // Given
            teacherEntity.setIsActive(false);
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(userRepository.save(any(UserEntity.class))).thenReturn(teacherEntity);

            // When
            userAccountService.unlockUserAccount(1L);

            // Then
            verify(userRepository).save(argThat(UserEntity::getIsActive));
        }
    }

    @Nested
    @DisplayName("updateUserProfile tests")
    class UpdateUserProfileTests {

        @Test
        @DisplayName("Should update user profile successfully")
        void shouldUpdateUserProfileSuccessfully() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(userRepository.existsByEmail("newemail@test.com")).thenReturn(false);
            when(userRepository.save(any(UserEntity.class))).thenReturn(teacherEntity);
            when(userMapper.toUserProfile(teacherEntity)).thenReturn(new UserProfile());

            // When
            UserProfile result = userAccountService.updateUserProfile(1L, "NewFirst", "NewLast", "newemail@test.com");

            // Then
            assertThat(result).isNotNull();
            verify(userRepository).save(any(UserEntity.class));
        }

        @Test
        @DisplayName("Should throw exception when email already in use")
        void shouldThrowExceptionWhenEmailInUse() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(userRepository.existsByEmail("existing@test.com")).thenReturn(true);

            // When/Then
            assertThatThrownBy(() -> userAccountService.updateUserProfile(1L, null, null, "existing@test.com"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Email already in use");
        }

        @Test
        @DisplayName("Should not check email uniqueness when email unchanged")
        void shouldNotCheckEmailWhenUnchanged() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(userRepository.save(any(UserEntity.class))).thenReturn(teacherEntity);
            when(userMapper.toUserProfile(teacherEntity)).thenReturn(new UserProfile());

            // When
            userAccountService.updateUserProfile(1L, "NewFirst", null, "teacher@test.com");

            // Then
            verify(userRepository, never()).existsByEmail(any());
        }
    }
}
