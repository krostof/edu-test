package com.edutest.service.assignmentservice;

import com.edutest.domain.assignment.Assignment;
import com.edutest.domain.assignment.coding.CodingAssignment;
import com.edutest.domain.assignment.coding.TestCase;
import com.edutest.domain.test.Test;
import com.edutest.persistence.entity.assignment.AssignmentEntity;
import com.edutest.persistence.entity.assignment.openquestion.OpenQuestionAssignmentEntity;
import com.edutest.persistence.entity.test.TestAttemptEntity;
import com.edutest.persistence.entity.test.TestEntity;
import com.edutest.persistence.repository.AssignmentJpaRepository;
import com.edutest.persistence.repository.TestAttemptJpaRepository;
import com.edutest.persistence.repository.TestRepository;
import com.edutest.util.AssignmentEntityMapper;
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
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AssignmentCommandServiceTest {

    @Mock private AssignmentJpaRepository assignmentJpaRepository;
    @Mock private AssignmentEntityMapper assignmentEntityMapper;
    @Mock private TestRepository testRepository;
    @Mock private TestMapper testMapper;
    @Mock private AssignmentQueryService assignmentQueryService;
    @Mock private AssignmentDomainMapper assignmentDomainMapper;
    @Mock private TestAttemptJpaRepository testAttemptJpaRepository;

    @InjectMocks
    private AssignmentCommandService assignmentCommandService;

    private Assignment openQuestionAssignment;
    private CodingAssignment codingAssignment;
    private TestAttemptEntity inProgressAttempt;
    private TestEntity testEntity;
    private Test testDomain;
    private AssignmentEntity savedEntity;

    @BeforeEach
    void setUp() {
        testEntity = new TestEntity();
        testEntity.setId(10L);
        testEntity.setStartDate(LocalDateTime.now().minusHours(1));
        testEntity.setEndDate(LocalDateTime.now().plusHours(2));

        testDomain = Test.builder()
                .startDate(LocalDateTime.now().minusHours(1))
                .endDate(LocalDateTime.now().plusHours(2))
                .build();
        testDomain.setId(10L);

        openQuestionAssignment = com.edutest.domain.assignment.openquestion.OpenQuestionAssignment.builder()
                .id(1L)
                .testId(10L)
                .title("Original Title")
                .description("Original desc")
                .points(5.0f)
                .orderNumber(1)
                .build();

        codingAssignment = CodingAssignment.builder()
                .id(2L)
                .testId(10L)
                .title("Coding Task")
                .description("Coding desc")
                .points(10.0f)
                .orderNumber(2)
                .timeLimitMs(3000)
                .memoryLimitMb(256)
                .allowedLanguages("java")
                .testCases(List.of())
                .build();

        inProgressAttempt = new TestAttemptEntity();
        inProgressAttempt.setId(99L);

        savedEntity = new OpenQuestionAssignmentEntity();
        savedEntity.setId(1L);
    }

    @Nested
    @DisplayName("updateAssignment with in-progress attempts")
    class UpdateAssignmentWithInProgressTests {

        @BeforeEach
        void setUpInProgress() {
            when(assignmentQueryService.findById(1L)).thenReturn(openQuestionAssignment);
            when(testAttemptJpaRepository.findInProgressByTestId(10L))
                    .thenReturn(List.of(inProgressAttempt));
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should allow updating title when attempts in progress")
        void shouldAllowTitleUpdateWhenInProgress() {
            when(assignmentJpaRepository.existsByTestEntityIdAndTitle(10L, "New Title")).thenReturn(false);
            when(assignmentEntityMapper.toEntity(any(), any())).thenReturn(savedEntity);
            when(assignmentJpaRepository.save(any())).thenReturn(savedEntity);
            when(assignmentEntityMapper.toDomain(savedEntity)).thenReturn(openQuestionAssignment);

            assertThatNoException().isThrownBy(() ->
                    assignmentCommandService.updateAssignment(1L, "New Title", null, null));
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should allow updating description when attempts in progress")
        void shouldAllowDescriptionUpdateWhenInProgress() {
            when(assignmentEntityMapper.toEntity(any(), any())).thenReturn(savedEntity);
            when(assignmentJpaRepository.save(any())).thenReturn(savedEntity);
            when(assignmentEntityMapper.toDomain(savedEntity)).thenReturn(openQuestionAssignment);

            assertThatNoException().isThrownBy(() ->
                    assignmentCommandService.updateAssignment(1L, null, "New desc", null));
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should block changing points when attempts in progress")
        void shouldBlockPointsChangeWhenInProgress() {
            assertThatThrownBy(() ->
                    assignmentCommandService.updateAssignment(1L, null, null, 8.0f))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("points");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should allow updating points when no attempts in progress")
        void shouldAllowPointsUpdateWhenNoInProgress() {
            when(assignmentQueryService.findById(1L)).thenReturn(openQuestionAssignment);
            when(testAttemptJpaRepository.findInProgressByTestId(10L)).thenReturn(List.of());
            when(assignmentEntityMapper.toEntity(any(), any())).thenReturn(savedEntity);
            when(assignmentJpaRepository.save(any())).thenReturn(savedEntity);
            when(assignmentEntityMapper.toDomain(savedEntity)).thenReturn(openQuestionAssignment);

            assertThatNoException().isThrownBy(() ->
                    assignmentCommandService.updateAssignment(1L, null, null, 8.0f));
        }
    }

    @Nested
    @DisplayName("updateCodingAssignment with in-progress attempts")
    class UpdateCodingAssignmentWithInProgressTests {

        @BeforeEach
        void setUpInProgress() {
            when(assignmentQueryService.findById(2L)).thenReturn(codingAssignment);
            when(testAttemptJpaRepository.findInProgressByTestId(10L))
                    .thenReturn(List.of(inProgressAttempt));
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should allow updating title when attempts in progress")
        void shouldAllowTitleUpdateWhenInProgress() {
            when(assignmentJpaRepository.existsByTestEntityIdAndTitle(10L, "New Name")).thenReturn(false);
            when(assignmentEntityMapper.toEntity(any(), any())).thenReturn(savedEntity);
            when(assignmentJpaRepository.save(any())).thenReturn(savedEntity);
            when(assignmentEntityMapper.toDomain(savedEntity)).thenReturn(codingAssignment);

            assertThatNoException().isThrownBy(() ->
                    assignmentCommandService.updateCodingAssignment(2L, "New Name", null, null,
                            null, null, null, null, null, null));
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should block changing points when attempts in progress")
        void shouldBlockPointsChangeWhenInProgress() {
            assertThatThrownBy(() ->
                    assignmentCommandService.updateCodingAssignment(2L, null, null, 20.0f,
                            null, null, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("scoring criteria");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should block changing testCases when attempts in progress")
        void shouldBlockTestCasesChangeWhenInProgress() {
            List<TestCase> newCases = List.of(TestCase.builder().inputData("1").expectedOutput("2").build());

            assertThatThrownBy(() ->
                    assignmentCommandService.updateCodingAssignment(2L, null, null, null,
                            null, null, null, null, null, newCases))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("scoring criteria");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should block changing timeLimitMs when attempts in progress")
        void shouldBlockTimeLimitMsChangeWhenInProgress() {
            assertThatThrownBy(() ->
                    assignmentCommandService.updateCodingAssignment(2L, null, null, null,
                            5000, null, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("scoring criteria");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should block changing allowedLanguages when attempts in progress")
        void shouldBlockAllowedLanguagesChangeWhenInProgress() {
            assertThatThrownBy(() ->
                    assignmentCommandService.updateCodingAssignment(2L, null, null, null,
                            null, null, "python", null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("scoring criteria");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should block changing memoryLimitMb when attempts in progress")
        void shouldBlockMemoryLimitMbChangeWhenInProgress() {
            assertThatThrownBy(() ->
                    assignmentCommandService.updateCodingAssignment(2L, null, null, null,
                            null, 512, null, null, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("scoring criteria");
        }
    }

    @Nested
    @DisplayName("deleteAssignment with in-progress attempts")
    class DeleteAssignmentWithInProgressTests {

        @org.junit.jupiter.api.Test
        @DisplayName("Should block deletion when attempts in progress")
        void shouldBlockDeletionWhenInProgress() {
            testEntity.setStartDate(LocalDateTime.now().plusDays(1));
            testEntity.setEndDate(LocalDateTime.now().plusDays(2));
            Test nonActiveTestDomain = Test.builder()
                    .startDate(LocalDateTime.now().plusDays(1))
                    .endDate(LocalDateTime.now().plusDays(2))
                    .build();
            nonActiveTestDomain.setId(10L);

            when(assignmentQueryService.findById(1L)).thenReturn(openQuestionAssignment);
            when(testRepository.findById(10L)).thenReturn(Optional.of(testEntity));
            when(testMapper.toDomain(testEntity)).thenReturn(nonActiveTestDomain);
            when(testAttemptJpaRepository.findInProgressByTestId(10L))
                    .thenReturn(List.of(inProgressAttempt));

            assertThatThrownBy(() -> assignmentCommandService.deleteAssignment(1L))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("students are taking the test");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should block deletion when test is active regardless of in-progress attempts")
        void shouldBlockDeletionWhenTestIsActive() {
            testEntity.setStartDate(LocalDateTime.now().minusHours(1));
            testEntity.setEndDate(LocalDateTime.now().plusHours(2));
            Test activeTest = Test.builder()
                    .startDate(LocalDateTime.now().minusHours(1))
                    .endDate(LocalDateTime.now().plusHours(2))
                    .build();
            activeTest.setId(10L);

            when(assignmentQueryService.findById(1L)).thenReturn(openQuestionAssignment);
            when(testRepository.findById(10L)).thenReturn(Optional.of(testEntity));
            when(testMapper.toDomain(testEntity)).thenReturn(activeTest);
            when(testAttemptJpaRepository.findInProgressByTestId(10L)).thenReturn(List.of());

            assertThatThrownBy(() -> assignmentCommandService.deleteAssignment(1L))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("active tests");
        }

        @org.junit.jupiter.api.Test
        @DisplayName("Should allow deletion when test is not active and no attempts in progress")
        void shouldAllowDeletionWhenNotActiveAndNoInProgress() {
            testEntity.setStartDate(LocalDateTime.now().plusDays(1));
            testEntity.setEndDate(LocalDateTime.now().plusDays(2));
            testDomain = Test.builder()
                    .startDate(LocalDateTime.now().plusDays(1))
                    .endDate(LocalDateTime.now().plusDays(2))
                    .build();
            testDomain.setId(10L);

            when(assignmentQueryService.findById(1L)).thenReturn(openQuestionAssignment);
            when(testRepository.findById(10L)).thenReturn(Optional.of(testEntity));
            when(testMapper.toDomain(testEntity)).thenReturn(testDomain);
            when(testAttemptJpaRepository.findInProgressByTestId(10L)).thenReturn(List.of());
            when(assignmentJpaRepository.findById(1L)).thenReturn(Optional.of(savedEntity));

            assertThatNoException().isThrownBy(() ->
                    assignmentCommandService.deleteAssignment(1L));
        }
    }
}
