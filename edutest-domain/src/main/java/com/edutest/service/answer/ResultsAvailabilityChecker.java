package com.edutest.service.answer;

import com.edutest.persistence.entity.test.TestEntity;
import com.edutest.persistence.repository.TestAttemptJpaRepository;
import com.edutest.persistence.repository.TestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class ResultsAvailabilityChecker {

    private final TestRepository testRepository;
    private final TestAttemptJpaRepository attemptRepository;

    @Transactional(readOnly = true)
    public boolean areResultsAvailable(TestEntity test) {
        if (test.isExpired()) {
            return true;
        }
        long eligibleStudentCount = testRepository.countEligibleStudents(test.getId());
        if (eligibleStudentCount <= 0) {
            return false;
        }
        long completedAttemptCount = attemptRepository
                .countByTestEntityIdAndIsCompleted(test.getId(), true);
        return completedAttemptCount >= eligibleStudentCount;
    }
}
