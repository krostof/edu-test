package com.edutest.service.answer;

import com.edutest.persistence.entity.test.TestEntity;
import com.edutest.persistence.repository.TestAttemptJpaRepository;
import com.edutest.persistence.repository.TestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResultsAvailabilityCheckerTest {

    @Mock
    private TestRepository testRepository;
    @Mock
    private TestAttemptJpaRepository attemptRepository;

    private ResultsAvailabilityChecker checker;

    @BeforeEach
    void setUp() {
        checker = new ResultsAvailabilityChecker(testRepository, attemptRepository);
    }

    private TestEntity testWithEndDate(LocalDateTime endDate) {
        TestEntity test = new TestEntity();
        test.setId(1L);
        test.setStartDate(endDate.minusHours(2));
        test.setEndDate(endDate);
        return test;
    }

    @Test
    @DisplayName("Test expired -> available")
    void expiredIsAvailable() {
        TestEntity test = testWithEndDate(LocalDateTime.now().minusMinutes(1));
        assertThat(checker.areResultsAvailable(test)).isTrue();
    }

    @Test
    @DisplayName("Before endDate and not everyone completed -> not available")
    void beforeEndNotAllCompleted() {
        TestEntity test = testWithEndDate(LocalDateTime.now().plusHours(1));
        when(testRepository.countEligibleStudents(1L)).thenReturn(3L);
        when(attemptRepository.countByTestEntityIdAndIsCompleted(1L, true)).thenReturn(2L);
        assertThat(checker.areResultsAvailable(test)).isFalse();
    }

    @Test
    @DisplayName("Before endDate but all eligible completed -> available")
    void beforeEndAllCompleted() {
        TestEntity test = testWithEndDate(LocalDateTime.now().plusHours(1));
        when(testRepository.countEligibleStudents(1L)).thenReturn(3L);
        when(attemptRepository.countByTestEntityIdAndIsCompleted(1L, true)).thenReturn(3L);
        assertThat(checker.areResultsAvailable(test)).isTrue();
    }

    @Test
    @DisplayName("Before endDate and no eligible students -> not available")
    void beforeEndNoEligible() {
        TestEntity test = testWithEndDate(LocalDateTime.now().plusHours(1));
        when(testRepository.countEligibleStudents(1L)).thenReturn(0L);
        lenient().when(attemptRepository.countByTestEntityIdAndIsCompleted(1L, true)).thenReturn(0L);
        assertThat(checker.areResultsAvailable(test)).isFalse();
    }
}
