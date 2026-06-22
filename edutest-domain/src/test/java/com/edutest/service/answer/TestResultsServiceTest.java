package com.edutest.service.answer;

import com.edutest.dto.TestResultResponseDto;
import com.edutest.persistence.entity.test.TestAttemptEntity;
import com.edutest.persistence.entity.test.TestEntity;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.repository.AssignmentJpaRepository;
import com.edutest.persistence.repository.AssignmentAnswerJpaRepository;
import com.edutest.persistence.repository.CodeSubmissionJpaRepository;
import com.edutest.persistence.repository.TestAttemptJpaRepository;
import com.edutest.service.attempt.AttemptAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TestResultsServiceTest {

    @Mock private TestAttemptJpaRepository testAttemptRepository;
    @Mock private AssignmentJpaRepository assignmentRepository;
    @Mock private AssignmentAnswerJpaRepository answerRepository;
    @Mock private CodeSubmissionJpaRepository codeSubmissionRepository;
    @Mock private AttemptAccessValidator attemptAccessValidator;
    @Mock private ResultsAvailabilityChecker resultsAvailabilityChecker;

    private TestResultsService service;

    @BeforeEach
    void setUp() {
        service = new TestResultsService(testAttemptRepository, assignmentRepository,
                answerRepository, codeSubmissionRepository, attemptAccessValidator,
                resultsAvailabilityChecker);
    }

    @Test
    @DisplayName("Finished but results gated -> blocked payload, no assignments loaded")
    void gatedReturnsBlocked() {
        LocalDateTime endDate = LocalDateTime.now().plusHours(1);
        TestEntity test = new TestEntity();
        test.setId(1L);
        test.setTitle("Quiz");
        test.setStartDate(endDate.minusHours(2));
        test.setEndDate(endDate);

        UserEntity student = new UserEntity();
        student.setId(100L);

        TestAttemptEntity attempt = new TestAttemptEntity();
        attempt.setTestEntity(test);
        attempt.setStudent(student);
        attempt.setStartedAt(endDate.minusHours(1));
        attempt.finish();

        when(testAttemptRepository.findByIdWithTestAndStudent(10L)).thenReturn(Optional.of(attempt));
        when(resultsAvailabilityChecker.areResultsAvailable(test)).thenReturn(false);

        TestResultResponseDto result = service.getTestResults(1L, 10L, 100L);

        assertThat(result.isResultsAvailable()).isFalse();
        assertThat(result.getAvailableAfter()).isEqualTo(endDate);
        assertThat(result.getTotalScore()).isNull();
        assertThat(result.getAssignmentResults()).isNull();
        verify(assignmentRepository, never()).findByTestEntityIdOrderByOrderNumber(1L);
    }
}
