package com.edutest.service.userservice;

import com.edutest.domain.user.User;
import com.edutest.domain.user.UserRole;
import com.edutest.persistence.entity.group.StudentGroupEntity;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.entity.user.UserEntityRole;
import com.edutest.persistence.repository.StudentGroupJpaRepository;
import com.edutest.persistence.repository.TestRepository;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserQueryServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private TestRepository testRepository;

    @Mock
    private StudentGroupJpaRepository studentGroupJpaRepository;

    @InjectMocks
    private UserQueryService userQueryService;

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
    @DisplayName("findById, findByUsername, findByEmail tests")
    class FindUserTests {

        @Test
        @DisplayName("Should find user by id")
        void shouldFindUserById() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(userMapper.toUser(teacherEntity)).thenReturn(teacherUser);

            // When
            User result = userQueryService.findById(1L);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getUsername()).isEqualTo("teacher1");
        }

        @Test
        @DisplayName("Should throw exception when user not found by id")
        void shouldThrowExceptionWhenUserNotFoundById() {
            // Given
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> userQueryService.findById(999L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("User not found");
        }

        @Test
        @DisplayName("Should find user by username")
        void shouldFindUserByUsername() {
            // Given
            when(userRepository.findByUsername("teacher1")).thenReturn(Optional.of(teacherEntity));
            when(userMapper.toUser(teacherEntity)).thenReturn(teacherUser);

            // When
            User result = userQueryService.findByUsername("teacher1");

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getUsername()).isEqualTo("teacher1");
        }

        @Test
        @DisplayName("Should find user by email")
        void shouldFindUserByEmail() {
            // Given
            when(userRepository.findByEmail("teacher@test.com")).thenReturn(Optional.of(teacherEntity));
            when(userMapper.toUser(teacherEntity)).thenReturn(teacherUser);

            // When
            User result = userQueryService.findByEmail("teacher@test.com");

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getEmail()).isEqualTo("teacher@test.com");
        }
    }

    @Nested
    @DisplayName("existsByUsername and existsByEmail tests")
    class ExistsTests {

        @Test
        @DisplayName("Should return true when username exists")
        void shouldReturnTrueWhenUsernameExists() {
            // Given
            when(userRepository.existsByUsername("teacher1")).thenReturn(true);

            // When
            boolean result = userQueryService.existsByUsername("teacher1");

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should return false when username does not exist")
        void shouldReturnFalseWhenUsernameDoesNotExist() {
            // Given
            when(userRepository.existsByUsername("nonexistent")).thenReturn(false);

            // When
            boolean result = userQueryService.existsByUsername("nonexistent");

            // Then
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("Should return true when email exists")
        void shouldReturnTrueWhenEmailExists() {
            // Given
            when(userRepository.existsByEmail("teacher@test.com")).thenReturn(true);

            // When
            boolean result = userQueryService.existsByEmail("teacher@test.com");

            // Then
            assertThat(result).isTrue();
        }
    }

    @Nested
    @DisplayName("getUserTestCount tests")
    class GetUserTestCountTests {

        @Test
        @DisplayName("Should return test count for user")
        void shouldReturnTestCountForUser() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(testRepository.countByCreatedBy(teacherEntity)).thenReturn(5L);

            // When
            int result = userQueryService.getUserTestCount(1L);

            // Then
            assertThat(result).isEqualTo(5);
        }

        @Test
        @DisplayName("Should return zero when user not found")
        void shouldReturnZeroWhenUserNotFoundForTestCount() {
            // Given
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            // When
            int result = userQueryService.getUserTestCount(999L);

            // Then
            assertThat(result).isEqualTo(0);
        }
    }
}
