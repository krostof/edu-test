package com.edutest.service.testservice;

import com.edutest.dto.StudentTestDto;
import com.edutest.persistence.entity.test.TestAttemptEntity;
import com.edutest.persistence.entity.test.TestEntity;
import com.edutest.service.answer.ResultsAvailabilityChecker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentTestDtoMapperTest {

    @Mock
    private ResultsAvailabilityChecker resultsAvailabilityChecker;

    private StudentTestDtoMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new StudentTestDtoMapper(resultsAvailabilityChecker);
    }

    private TestEntity test() {
        TestEntity test = new TestEntity();
        test.setId(1L);
        test.setTitle("Quiz");
        test.setStartDate(LocalDateTime.now().minusHours(2));
        test.setEndDate(LocalDateTime.now().plusHours(1));
        return test;
    }

    private TestAttemptEntity completedAttempt() {
        TestAttemptEntity attempt = new TestAttemptEntity();
        attempt.setId(10L);
        attempt.setStartedAt(LocalDateTime.now().minusHours(1));
        attempt.finish(8f);
        return attempt;
    }

    @Test
    @DisplayName("Completed attempt, results gated -> score is null")
    void gatedHidesScore() {
        TestEntity test = test();
        when(resultsAvailabilityChecker.areResultsAvailable(test)).thenReturn(false);

        StudentTestDto dto = mapper.toStudentTestDto(test, completedAttempt(), LocalDateTime.now());

        assertThat(dto.getAttemptStatus()).isEqualTo("COMPLETED");
        assertThat(dto.getScore()).isNull();
    }

    @Test
    @DisplayName("Completed attempt, results available -> score exposed")
    void availableShowsScore() {
        TestEntity test = test();
        when(resultsAvailabilityChecker.areResultsAvailable(test)).thenReturn(true);

        StudentTestDto dto = mapper.toStudentTestDto(test, completedAttempt(), LocalDateTime.now());

        assertThat(dto.getScore()).isEqualTo(8f);
    }
}
