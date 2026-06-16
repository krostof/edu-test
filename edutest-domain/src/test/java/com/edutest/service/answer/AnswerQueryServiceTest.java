package com.edutest.service.answer;

import com.edutest.dto.AnswerDto;
import com.edutest.persistence.entity.assignment.common.ChoiceOptionEntity;
import com.edutest.persistence.entity.assignment.singlechoice.SingleChoiceAnswerEntity;
import com.edutest.persistence.entity.assignment.singlechoice.SingleChoiceAssignmentEntity;
import com.edutest.persistence.entity.test.TestAttemptEntity;
import com.edutest.persistence.entity.test.TestEntity;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.repository.*;
import com.edutest.service.attempt.AttemptAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AnswerQueryServiceTest {

    @Mock
    private TestAttemptJpaRepository testAttemptRepository;

    @Mock
    private AssignmentJpaRepository assignmentRepository;

    @Mock
    private AssignmentAnswerJpaRepository answerRepository;

    @Mock
    private CodeSubmissionJpaRepository codeSubmissionRepository;

    private AnswerQueryService answerQueryService;

    private TestEntity testEntity;
    private TestAttemptEntity attemptEntity;
    private UserEntity studentEntity;
    private SingleChoiceAssignmentEntity assignmentEntity;
    private ChoiceOptionEntity optionEntity;

    @BeforeEach
    void setUp() {
        AttemptAssignmentLoader loader = new AttemptAssignmentLoader(
                testAttemptRepository, assignmentRepository, new AttemptAccessValidator());
        answerQueryService = new AnswerQueryService(
                loader, new AnswerDtoMapper(), answerRepository, codeSubmissionRepository);

        testEntity = new TestEntity();
        testEntity.setId(1L);
        testEntity.setTitle("Test Exam");
        testEntity.setAllowNavigation(true);

        studentEntity = new UserEntity();
        studentEntity.setId(100L);
        studentEntity.setUsername("student1");

        attemptEntity = new TestAttemptEntity();
        attemptEntity.setId(10L);
        attemptEntity.setTestEntity(testEntity);
        attemptEntity.setStudent(studentEntity);
        attemptEntity.setStartedAt(LocalDateTime.now());
        attemptEntity.setFinishedAt(null);

        assignmentEntity = new SingleChoiceAssignmentEntity();
        assignmentEntity.setId(5L);
        assignmentEntity.setTestEntity(testEntity);
        assignmentEntity.setTitle("Question 1");
        assignmentEntity.setPoints(10f);

        optionEntity = new ChoiceOptionEntity();
        optionEntity.setId(50L);
        optionEntity.setOptionText("Option A");
        optionEntity.setIsCorrect(true);
    }

    @Nested
    @DisplayName("getAnswer tests")
    class GetAnswerTests {

        @Test
        @DisplayName("Should return answer when found")
        void shouldReturnAnswerWhenFound() {
            SingleChoiceAnswerEntity existingAnswer = new SingleChoiceAnswerEntity();
            existingAnswer.setId(1L);
            existingAnswer.setAssignmentEntity(assignmentEntity);
            existingAnswer.setSelectedOption(optionEntity);
            existingAnswer.setAnsweredAt(LocalDateTime.now());

            when(testAttemptRepository.findByIdAndTestId(10L, 1L)).thenReturn(Optional.of(attemptEntity));
            when(assignmentRepository.findById(5L)).thenReturn(Optional.of(assignmentEntity));
            when(answerRepository.findByTestAttemptIdAndAssignmentId(10L, 5L)).thenReturn(Optional.of(existingAnswer));

            Optional<AnswerDto> result = answerQueryService.getAnswer(1L, 10L, 5L, 100L);

            assertThat(result).isPresent();
            assertThat(result.get().getSelectedOptionId()).isEqualTo(50L);
        }

        @Test
        @DisplayName("Should return empty when answer not found")
        void shouldReturnEmptyWhenNotFound() {
            when(testAttemptRepository.findByIdAndTestId(10L, 1L)).thenReturn(Optional.of(attemptEntity));
            when(assignmentRepository.findById(5L)).thenReturn(Optional.of(assignmentEntity));
            when(answerRepository.findByTestAttemptIdAndAssignmentId(10L, 5L)).thenReturn(Optional.empty());

            Optional<AnswerDto> result = answerQueryService.getAnswer(1L, 10L, 5L, 100L);

            assertThat(result).isEmpty();
        }
    }
}
