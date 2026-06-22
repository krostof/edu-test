package com.edutest.service.testservice;

import com.edutest.domain.test.Test;
import com.edutest.domain.user.User;
import com.edutest.domain.user.UserRole;
import com.edutest.persistence.entity.group.StudentGroupEntity;
import com.edutest.persistence.entity.test.TestAttemptEntity;
import com.edutest.persistence.entity.test.TestEntity;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.entity.user.UserEntityRole;
import com.edutest.persistence.repository.TestAttemptJpaRepository;
import com.edutest.persistence.repository.TestRepository;
import com.edutest.persistence.repository.UserRepository;
import com.edutest.util.TestMapper;
import com.edutest.util.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TestCommandServiceTest {

    @Mock private TestRepository testRepository;
    @Mock private UserRepository userRepository;
    @Mock private TestAttemptJpaRepository testAttemptJpaRepository;
    @Mock private UserMapper userMapper;
    @Mock private TestMapper testMapper;

    @InjectMocks
    private TestCommandService testCommandService;

    private UserEntity teacherEntity;
    private UserEntity studentEntity;
    private UserEntity adminEntity;
    private User teacherUser;
    private User studentUser;
    private TestEntity testEntity;
    private Test testDomain;
    private StudentGroupEntity groupEntity;

    @BeforeEach
    void setUp() {
        teacherEntity = new UserEntity();
        teacherEntity.setId(1L);
        teacherEntity.setUsername("teacher1");
        teacherEntity.setEmail("teacher@test.com");
        teacherEntity.setFirstName("John");
        teacherEntity.setLastName("Teacher");
        teacherEntity.setRole(UserEntityRole.TEACHER);
        teacherEntity.setIsActive(true);

        studentEntity = new UserEntity();
        studentEntity.setId(2L);
        studentEntity.setUsername("student1");
        studentEntity.setEmail("student@test.com");
        studentEntity.setFirstName("Jane");
        studentEntity.setLastName("Student");
        studentEntity.setRole(UserEntityRole.STUDENT);
        studentEntity.setIsActive(true);

        adminEntity = new UserEntity();
        adminEntity.setId(3L);
        adminEntity.setUsername("admin1");
        adminEntity.setEmail("admin@test.com");
        adminEntity.setFirstName("Admin");
        adminEntity.setLastName("User");
        adminEntity.setRole(UserEntityRole.ADMIN);
        adminEntity.setIsActive(true);

        teacherUser = User.builder()
                .username("teacher1")
                .roles(Set.of(UserRole.TEACHER))
                .build();

        studentUser = User.builder()
                .username("student1")
                .roles(Set.of(UserRole.STUDENT))
                .build();

        testEntity = new TestEntity();
        testEntity.setId(100L);
        testEntity.setTitle("Math Test");
        testEntity.setDescription("Basic math test");
        testEntity.setStartDate(LocalDateTime.now().plusDays(1));
        testEntity.setEndDate(LocalDateTime.now().plusDays(7));
        testEntity.setTimeLimit(60);
        testEntity.setAllowNavigation(true);
        testEntity.setRandomizeOrder(false);
        testEntity.setCreatedBy(teacherEntity);
        testEntity.setAssignedGroups(new ArrayList<>());
        testEntity.setAttempts(new ArrayList<>());

        testDomain = Test.builder()
                .title("Math Test")
                .description("Basic math test")
                .startDate(LocalDateTime.now().plusDays(1))
                .endDate(LocalDateTime.now().plusDays(7))
                .timeLimit(60)
                .allowNavigation(true)
                .randomizeOrder(false)
                .build();

        groupEntity = new StudentGroupEntity();
        groupEntity.setId(10L);
        groupEntity.setName("Group A");
        groupEntity.setDescription("First group");
    }

    @Nested
    @DisplayName("createTest tests")
    class CreateTestTests {

        @org.junit.jupiter.api.Test
        @DisplayName("Should create test successfully when user is teacher")
        void shouldCreateTestWhenUserIsTeacher() {
            // Given
            LocalDateTime startDate = LocalDateTime.now().plusDays(1);
            LocalDateTime endDate = LocalDateTime.now().plusDays(7);

            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(userMapper.toUser(teacherEntity)).thenReturn(teacherUser);
            when(testRepository.existsByTitleAndCreatedBy("New Test", teacherEntity)).thenReturn(false);
            when(testRepository.save(any(TestEntity.class))).thenReturn(testEntity);
            when(testMapper.toDomain(testEntity)).thenReturn(testDomain);

            // When
            Test result = testCommandService.createTest("New Test", "Description", startDate, endDate,
                    60, true, false, 1L);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getTitle()).isEqualTo("Math Test");
            verify(testRepository).save(any(TestEntity.class));
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should throw exception when creator not found")
        void shouldThrowExceptionWhenCreatorNotFound() {
            // Given
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> testCommandService.createTest("Test", "Desc",
                    LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(7),
                    60, true, false, 999L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Creator not found");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should throw exception when user is student")
        void shouldThrowExceptionWhenUserIsStudent() {
            // Given
            when(userRepository.findById(2L)).thenReturn(Optional.of(studentEntity));
            when(userMapper.toUser(studentEntity)).thenReturn(studentUser);

            // When/Then
            assertThatThrownBy(() -> testCommandService.createTest("Test", "Desc",
                    LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(7),
                    60, true, false, 2L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Only teachers can create tests");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should throw exception when title already exists for user")
        void shouldThrowExceptionWhenTitleAlreadyExists() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(userMapper.toUser(teacherEntity)).thenReturn(teacherUser);
            when(testRepository.existsByTitleAndCreatedBy("Existing Test", teacherEntity)).thenReturn(true);

            // When/Then
            assertThatThrownBy(() -> testCommandService.createTest("Existing Test", "Desc",
                    LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(7),
                    60, true, false, 1L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("already exists");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should throw exception when start date is after end date")
        void shouldThrowExceptionWhenStartDateAfterEndDate() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(userMapper.toUser(teacherEntity)).thenReturn(teacherUser);

            LocalDateTime startDate = LocalDateTime.now().plusDays(10);
            LocalDateTime endDate = LocalDateTime.now().plusDays(5);

            // When/Then
            assertThatThrownBy(() -> testCommandService.createTest("Test", "Desc",
                    startDate, endDate, 60, true, false, 1L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Start date cannot be after end date");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should throw exception when end date is in the past")
        void shouldThrowExceptionWhenEndDateInPast() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(userMapper.toUser(teacherEntity)).thenReturn(teacherUser);

            LocalDateTime startDate = LocalDateTime.now().minusDays(10);
            LocalDateTime endDate = LocalDateTime.now().minusDays(5);

            // When/Then
            assertThatThrownBy(() -> testCommandService.createTest("Test", "Desc",
                    startDate, endDate, 60, true, false, 1L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("End date cannot be in the past");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should throw exception when dates are null")
        void shouldThrowExceptionWhenDatesAreNull() {
            // Given
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(userMapper.toUser(teacherEntity)).thenReturn(teacherUser);

            // When/Then
            assertThatThrownBy(() -> testCommandService.createTest("Test", "Desc",
                    null, LocalDateTime.now().plusDays(7), 60, true, false, 1L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("cannot be null");
        }
    }

    @Nested
    @DisplayName("updateTest tests")
    class UpdateTestTests {

        @org.junit.jupiter.api.Test
        @DisplayName("Should update test title successfully")
        void shouldUpdateTestTitle() {
            // Given
            when(testRepository.findById(100L)).thenReturn(Optional.of(testEntity));
            when(testRepository.existsByTitleAndCreatedBy("Updated Title", teacherEntity)).thenReturn(false);
            when(testRepository.save(any(TestEntity.class))).thenReturn(testEntity);
            when(testMapper.toDomain(testEntity)).thenReturn(testDomain);

            // When
            Test result = testCommandService.updateTest(100L, "Updated Title", null, null, null, null, null, null);

            // Then
            assertThat(result).isNotNull();
            verify(testRepository).save(any(TestEntity.class));
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should throw exception when updating to existing title")
        void shouldThrowExceptionWhenUpdatingToExistingTitle() {
            // Given
            when(testRepository.findById(100L)).thenReturn(Optional.of(testEntity));
            when(testRepository.existsByTitleAndCreatedBy("Existing Title", teacherEntity)).thenReturn(true);

            // When/Then
            assertThatThrownBy(() -> testCommandService.updateTest(100L, "Existing Title", null, null, null, null, null, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("already exists");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should update test dates with validation")
        void shouldUpdateTestDatesWithValidation() {
            // Given
            LocalDateTime newStartDate = LocalDateTime.now().plusDays(2);
            LocalDateTime newEndDate = LocalDateTime.now().plusDays(10);

            when(testRepository.findById(100L)).thenReturn(Optional.of(testEntity));
            when(testRepository.save(any(TestEntity.class))).thenReturn(testEntity);
            when(testMapper.toDomain(testEntity)).thenReturn(testDomain);

            // When
            Test result = testCommandService.updateTest(100L, null, null, newStartDate, newEndDate, null, null, null);

            // Then
            assertThat(result).isNotNull();
            verify(testRepository).save(any(TestEntity.class));
        }
    }

    @Nested
    @DisplayName("updateTest with in-progress attempts")
    class UpdateTestWithInProgressAttemptsTests {

        private TestAttemptEntity inProgressAttempt;

        @BeforeEach
        void setUpInProgressAttempt() {
            inProgressAttempt = new TestAttemptEntity();
            inProgressAttempt.setId(50L);

            testEntity.setStartDate(LocalDateTime.now().minusHours(1));
            testEntity.setEndDate(LocalDateTime.now().plusHours(2));
            testEntity.setTimeLimit(60);
            testEntity.setAllowNavigation(true);
            testEntity.setRandomizeOrder(false);

            when(testRepository.findById(100L)).thenReturn(Optional.of(testEntity));
            when(testAttemptJpaRepository.findInProgressByTestId(100L))
                    .thenReturn(List.of(inProgressAttempt));
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should allow updating title when attempts in progress")
        void shouldAllowTitleUpdateWhenInProgress() {
            when(testRepository.existsByTitleAndCreatedBy("New Title", teacherEntity)).thenReturn(false);
            when(testRepository.save(any(TestEntity.class))).thenReturn(testEntity);
            when(testMapper.toDomain(testEntity)).thenReturn(testDomain);

            assertThatNoException().isThrownBy(() ->
                    testCommandService.updateTest(100L, "New Title", null, null, null, null, null, null));
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should allow extending endDate when attempts in progress")
        void shouldAllowExtendingEndDateWhenInProgress() {
            LocalDateTime extendedEnd = testEntity.getEndDate().plusDays(1);
            when(testRepository.save(any(TestEntity.class))).thenReturn(testEntity);
            when(testMapper.toDomain(testEntity)).thenReturn(testDomain);

            assertThatNoException().isThrownBy(() ->
                    testCommandService.updateTest(100L, null, null, null, extendedEnd, null, null, null));
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should allow extending timeLimit when attempts in progress")
        void shouldAllowExtendingTimeLimitWhenInProgress() {
            when(testRepository.save(any(TestEntity.class))).thenReturn(testEntity);
            when(testMapper.toDomain(testEntity)).thenReturn(testDomain);

            assertThatNoException().isThrownBy(() ->
                    testCommandService.updateTest(100L, null, null, null, null, 120, null, null));
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should block changing startDate when attempts in progress")
        void shouldBlockStartDateChangeWhenInProgress() {
            LocalDateTime newStart = LocalDateTime.now().plusDays(1);

            assertThatThrownBy(() ->
                    testCommandService.updateTest(100L, null, null, newStart, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("start date");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should block reducing endDate when attempts in progress")
        void shouldBlockReducingEndDateWhenInProgress() {
            LocalDateTime reducedEnd = testEntity.getEndDate().minusHours(1);

            assertThatThrownBy(() ->
                    testCommandService.updateTest(100L, null, null, null, reducedEnd, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("end date");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should block reducing timeLimit when attempts in progress")
        void shouldBlockReducingTimeLimitWhenInProgress() {
            assertThatThrownBy(() ->
                    testCommandService.updateTest(100L, null, null, null, null, 30, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("time limit");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should block adding timeLimit when there was none and attempts in progress")
        void shouldBlockAddingTimeLimitWhenNoneExistsAndInProgress() {
            testEntity.setTimeLimit(null);

            assertThatThrownBy(() ->
                    testCommandService.updateTest(100L, null, null, null, null, 60, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("time limit");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should block changing allowNavigation when attempts in progress")
        void shouldBlockAllowNavigationChangeWhenInProgress() {
            assertThatThrownBy(() ->
                    testCommandService.updateTest(100L, null, null, null, null, null, false, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("navigation");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should block changing randomizeOrder when attempts in progress")
        void shouldBlockRandomizeOrderChangeWhenInProgress() {
            assertThatThrownBy(() ->
                    testCommandService.updateTest(100L, null, null, null, null, null, null, true))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("randomization");
        }
    }

    @Nested
    @DisplayName("deleteTest tests")
    class DeleteTestTests {

        @org.junit.jupiter.api.Test
        @DisplayName("Should soft-delete test when no attempts exist")
        void shouldSoftDeleteTestWhenNoAttempts() {
            // Given
            testEntity.setAttempts(new ArrayList<>());
            when(testRepository.findById(100L)).thenReturn(Optional.of(testEntity));

            // When
            testCommandService.deleteTest(100L);

            // Then
            assertThat(testEntity.getDeletedAt()).isNotNull();
            verify(testRepository).save(testEntity);
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should soft-delete test even when attempts exist (attempts preserved for audit)")
        void shouldSoftDeleteTestWhenAttemptsExist() {
            // Given
            List<TestAttemptEntity> attempts = new ArrayList<>();
            attempts.add(new TestAttemptEntity());
            testEntity.setAttempts(attempts);
            when(testRepository.findById(100L)).thenReturn(Optional.of(testEntity));

            // When
            testCommandService.deleteTest(100L);

            // Then
            assertThat(testEntity.getDeletedAt()).isNotNull();
            verify(testRepository).save(testEntity);
            verify(testRepository, never()).deleteById(any());
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should throw exception when test not found")
        void shouldThrowExceptionWhenTestNotFoundForDelete() {
            // Given
            when(testRepository.findById(999L)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> testCommandService.deleteTest(999L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Test not found");
        }
    }
}
