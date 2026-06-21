package com.edutest.service.answer;

import com.edutest.persistence.entity.assignment.AssignmentEntity;
import com.edutest.persistence.entity.test.TestAttemptEntity;
import com.edutest.persistence.repository.AssignmentJpaRepository;
import com.edutest.persistence.repository.TestAttemptJpaRepository;
import com.edutest.service.attempt.AttemptAccessValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Shared load-and-validate helpers for the answer flow (submit / read / run).
 * Pulled out of {@code AnswerSubmissionService} so command, query and preview
 * services reuse the exact same attempt/assignment resolution and ownership checks.
 */
@Component
@RequiredArgsConstructor
public class AttemptAssignmentLoader {

    private final TestAttemptJpaRepository testAttemptRepository;
    private final AssignmentJpaRepository assignmentRepository;
    private final AttemptAccessValidator attemptAccessValidator;

    public TestAttemptEntity getAttemptForStudent(Long testId, Long attemptId, Long studentId) {
        TestAttemptEntity attempt = testAttemptRepository.findByIdAndTestId(attemptId, testId)
                .orElseThrow(() -> new IllegalArgumentException("Test attempt not found"));

        attemptAccessValidator.validateStudentOwnership(attempt, studentId);

        return attempt;
    }

    public void assertInProgress(TestAttemptEntity attempt) {
        if (attempt.isFinished()) {
            throw new IllegalStateException("Test attempt is already completed");
        }

        if (attempt.isTimeExpired()) {
            throw new IllegalStateException("Test time has expired");
        }
    }

    public AssignmentEntity getAssignmentForTest(Long testId, Long assignmentId) {
        AssignmentEntity assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Assignment not found"));

        if (!assignment.getTestEntity().getId().equals(testId)) {
            throw new IllegalArgumentException("Assignment does not belong to this test");
        }

        return assignment;
    }
}
