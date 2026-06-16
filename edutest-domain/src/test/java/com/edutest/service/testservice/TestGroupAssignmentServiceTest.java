package com.edutest.service.testservice;

import com.edutest.domain.group.StudentGroup;
import com.edutest.domain.test.Test;
import com.edutest.domain.user.User;
import com.edutest.domain.user.UserRole;
import com.edutest.persistence.entity.group.StudentGroupEntity;
import com.edutest.persistence.entity.test.TestAttemptEntity;
import com.edutest.persistence.entity.test.TestEntity;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.entity.user.UserEntityRole;
import com.edutest.persistence.repository.StudentGroupJpaRepository;
import com.edutest.persistence.repository.TestRepository;
import com.edutest.util.TestMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;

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
class TestGroupAssignmentServiceTest {

    @Mock private TestRepository testRepository;
    @Mock private StudentGroupJpaRepository studentGroupJpaRepository;
    @Mock private TestMapper testMapper;
    @Mock private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private TestGroupAssignmentService testGroupAssignmentService;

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
    @DisplayName("assignGroupToTest tests")
    class AssignGroupToTestTests {

        @org.junit.jupiter.api.Test
        @DisplayName("Should assign group to test successfully")
        void shouldAssignGroupToTest() {
            // Given
            when(testRepository.findById(100L)).thenReturn(Optional.of(testEntity));
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));
            when(testRepository.save(any(TestEntity.class))).thenReturn(testEntity);
            when(testMapper.toDomain(testEntity)).thenReturn(testDomain);

            // When
            Test result = testGroupAssignmentService.assignGroupToTest(100L, 10L);

            // Then
            assertThat(result).isNotNull();
            verify(testRepository).save(any(TestEntity.class));
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should throw exception when group already assigned")
        void shouldThrowExceptionWhenGroupAlreadyAssigned() {
            // Given
            testEntity.getAssignedGroups().add(groupEntity);
            when(testRepository.findById(100L)).thenReturn(Optional.of(testEntity));
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));

            // When/Then
            assertThatThrownBy(() -> testGroupAssignmentService.assignGroupToTest(100L, 10L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Group is already assigned");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should throw exception when test not found")
        void shouldThrowExceptionWhenTestNotFoundForAssign() {
            // Given
            when(testRepository.findById(999L)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> testGroupAssignmentService.assignGroupToTest(999L, 10L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Test not found");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should throw exception when group not found")
        void shouldThrowExceptionWhenGroupNotFound() {
            // Given
            when(testRepository.findById(100L)).thenReturn(Optional.of(testEntity));
            when(studentGroupJpaRepository.findById(999L)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> testGroupAssignmentService.assignGroupToTest(100L, 999L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Group not found");
        }
    }

    @Nested
    @DisplayName("removeGroupFromTest tests")
    class RemoveGroupFromTestTests {

        @org.junit.jupiter.api.Test
        @DisplayName("Should remove group from test successfully")
        void shouldRemoveGroupFromTest() {
            // Given
            testEntity.getAssignedGroups().add(groupEntity);
            when(testRepository.findById(100L)).thenReturn(Optional.of(testEntity));
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));
            when(testRepository.save(any(TestEntity.class))).thenReturn(testEntity);
            when(testMapper.toDomain(testEntity)).thenReturn(testDomain);

            // When
            Test result = testGroupAssignmentService.removeGroupFromTest(100L, 10L);

            // Then
            assertThat(result).isNotNull();
            verify(testRepository).save(any(TestEntity.class));
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should throw exception when group not assigned to test")
        void shouldThrowExceptionWhenGroupNotAssigned() {
            // Given
            when(testRepository.findById(100L)).thenReturn(Optional.of(testEntity));
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));

            // When/Then
            assertThatThrownBy(() -> testGroupAssignmentService.removeGroupFromTest(100L, 10L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Group is not assigned");
        }
    }

    @Nested
    @DisplayName("getTestGroups tests")
    class GetTestGroupsTests {

        @org.junit.jupiter.api.Test
        @DisplayName("Should get groups for test")
        void shouldGetGroupsForTest() {
            // Given
            testEntity.getAssignedGroups().add(groupEntity);
            when(testRepository.findById(100L)).thenReturn(Optional.of(testEntity));

            // When
            List<StudentGroup> result = testGroupAssignmentService.getTestGroups(100L);

            // Then
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getName()).isEqualTo("Group A");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should return empty list when no groups assigned")
        void shouldReturnEmptyListWhenNoGroups() {
            // Given
            when(testRepository.findById(100L)).thenReturn(Optional.of(testEntity));

            // When
            List<StudentGroup> result = testGroupAssignmentService.getTestGroups(100L);

            // Then
            assertThat(result).isEmpty();
        }
    }
}
