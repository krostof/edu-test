package com.edutest.service.userservice;

import com.edutest.domain.user.User;
import com.edutest.domain.user.UserRole;
import com.edutest.persistance.entity.group.StudentGroupEntity;
import com.edutest.persistance.entity.test.TestEntity;
import com.edutest.persistance.entity.user.UserEntity;
import com.edutest.persistance.entity.user.UserEntityRole;
import com.edutest.persistance.repository.StudentGroupJpaRepository;
import com.edutest.persistance.repository.TestRepository;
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

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserPermissionServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private StudentGroupJpaRepository studentGroupJpaRepository;

    @Mock
    private TestRepository testRepository;

    @InjectMocks
    private UserPermissionService userPermissionService;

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
    @DisplayName("canUserCreateTests tests")
    class CanUserCreateTestsTests {

        @Test
        @DisplayName("Should return true for teacher")
        void shouldReturnTrueForTeacher() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));

            // When
            boolean result = userPermissionService.canUserCreateTests(1L);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should return false for admin without teacher role")
        void shouldReturnFalseForAdminWithoutTeacherRole() {
            // Given - admin only has ADMIN role, not TEACHER
            when(userRepository.findById(3L)).thenReturn(Optional.of(adminEntity));

            // When
            boolean result = userPermissionService.canUserCreateTests(3L);

            // Then - According to POPRAWKI.md, only TEACHER role can create tests
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("Should return false for student")
        void shouldReturnFalseForStudent() {
            // Given
            when(userRepository.findById(2L)).thenReturn(Optional.of(studentEntity));

            // When
            boolean result = userPermissionService.canUserCreateTests(2L);

            // Then
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("Should return false when user not found")
        void shouldReturnFalseWhenUserNotFound() {
            // Given
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            // When
            boolean result = userPermissionService.canUserCreateTests(999L);

            // Then
            assertThat(result).isFalse();
        }
    }

    @Nested
    @DisplayName("canUserAccessGroup tests")
    class CanUserAccessGroupTests {

        @Test
        @DisplayName("Should return true for admin accessing any group")
        void shouldReturnTrueForAdminAccessingAnyGroup() {
            // Given
            when(userRepository.findById(3L)).thenReturn(Optional.of(adminEntity));

            // When
            boolean result = userPermissionService.canUserAccessGroup(3L, 10L);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should return true for student accessing own group")
        void shouldReturnTrueForStudentAccessingOwnGroup() {
            // Given
            studentEntity.setStudentGroup(groupEntity);
            when(userRepository.findById(2L)).thenReturn(Optional.of(studentEntity));

            // When
            boolean result = userPermissionService.canUserAccessGroup(2L, 10L);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should return false for student accessing other group")
        void shouldReturnFalseForStudentAccessingOtherGroup() {
            // Given
            studentEntity.setStudentGroup(groupEntity);
            when(userRepository.findById(2L)).thenReturn(Optional.of(studentEntity));

            // When
            boolean result = userPermissionService.canUserAccessGroup(2L, 20L);

            // Then
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("Should return true for teacher accessing managed group")
        void shouldReturnTrueForTeacherAccessingManagedGroup() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(studentGroupJpaRepository.findByTeacher(teacherEntity)).thenReturn(List.of(groupEntity));

            // When
            boolean result = userPermissionService.canUserAccessGroup(1L, 10L);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should return false for teacher not managing group")
        void shouldReturnFalseForTeacherNotManagingGroup() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(studentGroupJpaRepository.findByTeacher(teacherEntity)).thenReturn(List.of());

            // When
            boolean result = userPermissionService.canUserAccessGroup(1L, 10L);

            // Then
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("Should return false when user not found")
        void shouldReturnFalseWhenUserNotFound() {
            // Given
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            // When
            boolean result = userPermissionService.canUserAccessGroup(999L, 10L);

            // Then
            assertThat(result).isFalse();
        }
    }

    @Nested
    @DisplayName("hasUserPermission tests")
    class HasUserPermissionTests {

        @Test
        @DisplayName("Should return true for teacher with CREATE_TEST permission")
        void shouldReturnTrueForTeacherCreateTest() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));

            // When
            boolean result = userPermissionService.hasUserPermission(1L, "CREATE_TEST");

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should return true for admin with MANAGE_USERS permission")
        void shouldReturnTrueForAdminManageUsers() {
            // Given
            when(userRepository.findById(3L)).thenReturn(Optional.of(adminEntity));

            // When
            boolean result = userPermissionService.hasUserPermission(3L, "MANAGE_USERS");

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should return false for teacher with MANAGE_USERS permission")
        void shouldReturnFalseForTeacherManageUsers() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));

            // When
            boolean result = userPermissionService.hasUserPermission(1L, "MANAGE_USERS");

            // Then
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("Should return true for student with TAKE_TESTS permission")
        void shouldReturnTrueForStudentTakeTests() {
            // Given
            when(userRepository.findById(2L)).thenReturn(Optional.of(studentEntity));

            // When
            boolean result = userPermissionService.hasUserPermission(2L, "TAKE_TESTS");

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should return false for teacher with TAKE_TESTS permission")
        void shouldReturnFalseForTeacherTakeTests() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));

            // When
            boolean result = userPermissionService.hasUserPermission(1L, "TAKE_TESTS");

            // Then
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("Should return false for unknown permission")
        void shouldReturnFalseForUnknownPermission() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));

            // When
            boolean result = userPermissionService.hasUserPermission(1L, "UNKNOWN_PERMISSION");

            // Then
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("Should return false when user not found")
        void shouldReturnFalseWhenUserNotFoundForPermission() {
            // Given
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            // When
            boolean result = userPermissionService.hasUserPermission(999L, "CREATE_TEST");

            // Then
            assertThat(result).isFalse();
        }
    }

    @Nested
    @DisplayName("canStudentTakeTest tests")
    class CanStudentTakeTestTests {

        @Test
        @DisplayName("Should return false when user is not a student")
        void shouldReturnFalseWhenUserIsNotStudent() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));

            // When
            boolean result = userPermissionService.canStudentTakeTest(1L, 100L);

            // Then
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("Should return false when user not found")
        void shouldReturnFalseWhenUserNotFoundForTakeTest() {
            // Given
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            // When
            boolean result = userPermissionService.canStudentTakeTest(999L, 100L);

            // Then
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("Should return false when test not found")
        void shouldReturnFalseWhenTestNotFound() {
            // Given
            when(userRepository.findById(2L)).thenReturn(Optional.of(studentEntity));
            when(testRepository.findById(999L)).thenReturn(Optional.empty());

            // When
            boolean result = userPermissionService.canStudentTakeTest(2L, 999L);

            // Then
            assertThat(result).isFalse();
        }
    }
}
