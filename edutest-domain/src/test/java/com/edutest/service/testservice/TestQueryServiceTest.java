package com.edutest.service.testservice;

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
import com.edutest.persistence.repository.UserRepository;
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
class TestQueryServiceTest {

    @Mock private TestRepository testRepository;
    @Mock private UserRepository userRepository;
    @Mock private StudentGroupJpaRepository studentGroupJpaRepository;
    @Mock private TestMapper testMapper;

    @InjectMocks
    private TestQueryService testQueryService;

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
    @DisplayName("findById tests")
    class FindByIdTests {

        @org.junit.jupiter.api.Test
        @DisplayName("Should find test by id")
        void shouldFindTestById() {
            // Given
            when(testRepository.findById(100L)).thenReturn(Optional.of(testEntity));
            when(testMapper.toDomain(testEntity)).thenReturn(testDomain);

            // When
            Test result = testQueryService.findById(100L);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getTitle()).isEqualTo("Math Test");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should throw exception when test not found")
        void shouldThrowExceptionWhenTestNotFound() {
            // Given
            when(testRepository.findById(999L)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> testQueryService.findById(999L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Test not found");
        }
    }

    @Nested
    @DisplayName("findTestsByGroup tests")
    class FindTestsByGroupTests {

        @org.junit.jupiter.api.Test
        @DisplayName("Should find tests by group")
        void shouldFindTestsByGroup() {
            // Given
            when(studentGroupJpaRepository.existsById(10L)).thenReturn(true);
            when(testRepository.findTestsByGroupId(10L)).thenReturn(List.of(testEntity));
            when(testMapper.toDomain(testEntity)).thenReturn(testDomain);

            // When
            List<Test> result = testQueryService.findTestsByGroup(10L);

            // Then
            assertThat(result).hasSize(1);
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should throw exception when group not found")
        void shouldThrowExceptionWhenGroupNotFoundForFindTests() {
            // Given
            when(studentGroupJpaRepository.existsById(999L)).thenReturn(false);

            // When/Then
            assertThatThrownBy(() -> testQueryService.findTestsByGroup(999L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Group not found");
        }
    }
}
