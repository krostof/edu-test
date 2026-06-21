package com.edutest.service.attempt;

import com.edutest.persistence.entity.test.TestAttemptEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

@Component
public class AttemptAccessValidator {

    public void validateOwnership(TestAttemptEntity attempt, Long testId, Long studentId) {
        if (!attempt.getTestEntity().getId().equals(testId)) {
            throw new IllegalArgumentException("Test attempt does not belong to this test");
        }
        validateStudentOwnership(attempt, studentId);
    }

    public void validateStudentOwnership(TestAttemptEntity attempt, Long studentId) {
        if (!attempt.getStudent().getId().equals(studentId)) {
            throw new AccessDeniedException("You do not have access to this test attempt");
        }
    }
}
