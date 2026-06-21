package com.edutest.service.answer;

import com.edutest.dto.AnswerDto;
import com.edutest.dto.SubmitAnswerRequestDto;
import com.edutest.persistence.entity.assignment.AssignmentEntity;
import com.edutest.persistence.entity.assignment.AssignmentType;
import com.edutest.persistence.entity.assignment.coding.CodingAssignmentEntity;
import com.edutest.persistence.entity.assignment.common.AssignmentAnswerEntity;
import com.edutest.persistence.entity.assignment.common.ChoiceOptionEntity;
import com.edutest.persistence.entity.assignment.multiplechoice.MultipleChoiceAnswerEntity;
import com.edutest.persistence.entity.assignment.openquestion.OpenQuestionAnswerEntity;
import com.edutest.persistence.entity.assignment.singlechoice.SingleChoiceAnswerEntity;
import com.edutest.persistence.entity.code.CodeSubmissionEntity;
import com.edutest.persistence.entity.test.TestAttemptEntity;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.repository.AssignmentAnswerJpaRepository;
import com.edutest.persistence.repository.ChoiceOptionJpaRepository;
import com.edutest.persistence.repository.CodeSubmissionJpaRepository;
import com.edutest.persistence.repository.TestAttemptJpaRepository;
import com.edutest.persistence.repository.UserRepository;
import com.edutest.service.attempt.AttemptRandomizationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnswerCommandService {

    private final AttemptAssignmentLoader loader;
    private final AnswerDtoMapper answerDtoMapper;
    private final TestAttemptJpaRepository testAttemptRepository;
    private final AssignmentAnswerJpaRepository answerRepository;
    private final CodeSubmissionJpaRepository codeSubmissionRepository;
    private final ChoiceOptionJpaRepository choiceOptionRepository;
    private final UserRepository userRepository;
    private final AttemptRandomizationService randomizationService;

    @Transactional
    public AnswerDto submitAnswer(Long testId, Long attemptId, Long assignmentId, Long studentId, SubmitAnswerRequestDto request) {
        TestAttemptEntity attempt = loader.getAttemptForStudent(testId, attemptId, studentId);
        AssignmentEntity assignment = loader.getAssignmentForTest(testId, assignmentId);

        // Validate navigation restrictions
        validateNavigationRestrictions(attempt, assignmentId);

        AssignmentType type = assignment.getType();

        if (type == AssignmentType.CODING) {
            CodeSubmissionEntity submission = submitCodeAnswer(attempt, (CodingAssignmentEntity) assignment, studentId, request);
            return answerDtoMapper.toDto(submission);
        } else {
            AssignmentAnswerEntity answer = submitNonCodeAnswer(attempt, assignment, studentId, request);
            return answerDtoMapper.toDto(answer);
        }
    }

    private void validateNavigationRestrictions(TestAttemptEntity attempt, Long assignmentId) {
        // If navigation is allowed, no restrictions
        if (Boolean.TRUE.equals(attempt.getTestEntity().getAllowNavigation())) {
            return;
        }

        // Get the assignment's position in the randomized order
        List<Long> assignmentOrder = randomizationService.getAssignmentOrder(attempt);
        if (assignmentOrder.isEmpty()) {
            // Fallback to original order if no randomization data
            return;
        }

        int questionIndex = assignmentOrder.indexOf(assignmentId);
        if (questionIndex == -1) {
            log.warn("Assignment {} not found in order for attempt {}", assignmentId, attempt.getId());
            return;
        }

        Integer currentIndex = attempt.getCurrentQuestionIndex();
        if (currentIndex == null) {
            currentIndex = 0;
        }

        // Cannot go back to previous questions
        if (questionIndex < currentIndex) {
            throw new IllegalStateException("Navigation to previous questions is not allowed. Current question: " +
                    (currentIndex + 1) + ", attempted question: " + (questionIndex + 1));
        }

        // Update current question index if moving forward
        if (questionIndex > currentIndex) {
            attempt.setCurrentQuestionIndex(questionIndex);
            testAttemptRepository.save(attempt);
            log.debug("Updated current question index to {} for attempt {}", questionIndex, attempt.getId());
        }
    }

    private AssignmentAnswerEntity submitNonCodeAnswer(
            TestAttemptEntity attempt,
            AssignmentEntity assignment,
            Long studentId,
            SubmitAnswerRequestDto request) {

        loader.assertInProgress(attempt);

        UserEntity student = userRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));

        Optional<AssignmentAnswerEntity> existingAnswer =
                answerRepository.findByTestAttemptIdAndAssignmentId(attempt.getId(), assignment.getId());

        AssignmentAnswerEntity answer;

        switch (assignment.getType()) {
            case SINGLE_CHOICE -> {
                answer = existingAnswer.map(a -> (SingleChoiceAnswerEntity) a)
                        .orElseGet(SingleChoiceAnswerEntity::new);
                updateSingleChoiceAnswer((SingleChoiceAnswerEntity) answer, request.getSelectedOptionId());
            }
            case MULTIPLE_CHOICE -> {
                answer = existingAnswer.map(a -> (MultipleChoiceAnswerEntity) a)
                        .orElseGet(MultipleChoiceAnswerEntity::new);
                updateMultipleChoiceAnswer((MultipleChoiceAnswerEntity) answer, request.getSelectedOptionIds());
            }
            case OPEN_QUESTION -> {
                answer = existingAnswer.map(a -> (OpenQuestionAnswerEntity) a)
                        .orElseGet(OpenQuestionAnswerEntity::new);
                updateOpenQuestionAnswer((OpenQuestionAnswerEntity) answer, request.getAnswerText());
            }
            default -> throw new IllegalArgumentException("Unsupported assignment type: " + assignment.getType());
        }

        if (existingAnswer.isEmpty()) {
            answer.setAssignmentEntity(assignment);
            answer.setTestAttemptEntity(attempt);
            answer.setStudent(student);
        }

        answer.setAnsweredAt(LocalDateTime.now());

        return answerRepository.save(answer);
    }

    private void updateSingleChoiceAnswer(SingleChoiceAnswerEntity answer, Long selectedOptionId) {
        if (selectedOptionId == null) {
            answer.setSelectedOption(null);
        } else {
            ChoiceOptionEntity option = choiceOptionRepository.findById(selectedOptionId)
                    .orElseThrow(() -> new IllegalArgumentException("Option not found: " + selectedOptionId));
            answer.setSelectedOption(option);
        }
    }

    private void updateMultipleChoiceAnswer(MultipleChoiceAnswerEntity answer, List<Long> selectedOptionIds) {
        if (selectedOptionIds == null || selectedOptionIds.isEmpty()) {
            answer.setSelectedOptions(new ArrayList<>());
        } else {
            List<ChoiceOptionEntity> options = choiceOptionRepository.findAllByIds(selectedOptionIds);
            if (options.size() != selectedOptionIds.size()) {
                throw new IllegalArgumentException("One or more options not found");
            }
            answer.setSelectedOptions(options);
        }
    }

    private void updateOpenQuestionAnswer(OpenQuestionAnswerEntity answer, String answerText) {
        answer.setAnswerText(answerText);
        if (answerText != null) {
            answer.setCharacterCount(answerText.length());
            answer.setWordCount(countWords(answerText));
        } else {
            answer.setCharacterCount(0);
            answer.setWordCount(0);
        }
    }

    private int countWords(String text) {
        if (text == null || text.trim().isEmpty()) {
            return 0;
        }
        return text.trim().split("\\s+").length;
    }

    private CodeSubmissionEntity submitCodeAnswer(
            TestAttemptEntity attempt,
            CodingAssignmentEntity assignment,
            Long studentId,
            SubmitAnswerRequestDto request) {

        loader.assertInProgress(attempt);

        if (request.getSourceCode() == null || request.getSourceCode().trim().isEmpty()) {
            throw new IllegalArgumentException("Source code is required for coding assignments");
        }

        if (request.getProgrammingLanguage() == null || request.getProgrammingLanguage().trim().isEmpty()) {
            throw new IllegalArgumentException("Programming language is required for coding assignments");
        }

        if (!assignment.isLanguageAllowed(request.getProgrammingLanguage())) {
            throw new IllegalArgumentException("Programming language '" + request.getProgrammingLanguage()
                    + "' is not allowed for this assignment. Allowed: " + assignment.getAllowedLanguagesList());
        }

        UserEntity student = userRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));

        CodeSubmissionEntity submission = codeSubmissionRepository
                .findByTestAttemptIdAndAssignmentId(attempt.getId(), assignment.getId())
                .orElse(CodeSubmissionEntity.builder()
                        .assignment(assignment)
                        .testAttempt(attempt)
                        .student(student)
                        .build());

        // Auto-save: only persist source code + language. Execution is triggered explicitly
        // by runCode(...) or as a safety net at test submission via autoGradeAllAnswers().
        submission.setSourceCode(request.getSourceCode());
        submission.setProgrammingLanguage(request.getProgrammingLanguage());
        submission.setSubmittedAt(LocalDateTime.now());

        return codeSubmissionRepository.save(submission);
    }
}
