package com.edutest.service.answer;

import com.edutest.dto.AnswerDto;
import com.edutest.dto.TestCaseResultDto;
import com.edutest.persistence.entity.test.TestCaseResultEntity;
import com.edutest.persistence.entity.assignment.AssignmentType;
import com.edutest.persistence.entity.assignment.common.AssignmentAnswerEntity;
import com.edutest.persistence.entity.assignment.multiplechoice.MultipleChoiceAnswerEntity;
import com.edutest.persistence.entity.assignment.openquestion.OpenQuestionAnswerEntity;
import com.edutest.persistence.entity.assignment.singlechoice.SingleChoiceAnswerEntity;
import com.edutest.persistence.entity.code.CodeSubmissionEntity;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Maps answer/code-submission entities to the student-facing {@link AnswerDto}.
 * Pure entity->DTO function with no persistence side effects.
 */
@Component
public class AnswerDtoMapper {

    public AnswerDto toDto(AssignmentAnswerEntity answer) {
        AnswerDto.AnswerDtoBuilder builder = AnswerDto.builder()
                .id(answer.getId())
                .assignmentId(answer.getAssignmentEntity().getId())
                .assignmentType(answer.getAssignmentEntity().getType().name())
                .answeredAt(answer.getAnsweredAt())
                .score(answer.getScore())
                .isGraded(answer.getIsGraded())
                .teacherFeedback(answer.getTeacherFeedback());

        switch (answer) {
            case SingleChoiceAnswerEntity singleChoice -> builder.selectedOptionId(singleChoice.getSelectedOptionId());
            case MultipleChoiceAnswerEntity multipleChoice ->
                    builder.selectedOptionIds(multipleChoice.getSelectedOptionIds());
            case OpenQuestionAnswerEntity openQuestion -> {
                builder.answerText(openQuestion.getAnswerText());
                builder.wordCount(openQuestion.getWordCount());
                builder.characterCount(openQuestion.getCharacterCount());
            }
            default -> {
            }
        }

        return builder.build();
    }

    public AnswerDto toDto(CodeSubmissionEntity submission) {
        List<TestCaseResultEntity> results = submission.getTestCaseResults();
        List<TestCaseResultDto> resultDtos = results == null ? List.of()
                : results.stream()
                        .map(this::mapTestCaseResult)
                        .collect(Collectors.toList());

        int passed = (int) (results == null ? 0L : results.stream()
                .filter(r -> Boolean.TRUE.equals(r.getPassed()))
                .count());
        int total = results == null ? 0 : results.size();

        return AnswerDto.builder()
                .id(submission.getId())
                .assignmentId(submission.getAssignment().getId())
                .assignmentType(AssignmentType.CODING.name())
                .answeredAt(submission.getSubmittedAt())
                .sourceCode(submission.getSourceCode())
                .programmingLanguage(submission.getProgrammingLanguage())
                .compilationStatus(submission.getCompilationStatus() != null
                        ? submission.getCompilationStatus().name() : null)
                .compilationError(submission.getCompilationError())
                .executionStatus(submission.getExecutionStatus() != null
                        ? submission.getExecutionStatus().name() : null)
                .testCaseResults(resultDtos)
                .testCasesPassed(passed)
                .testCasesTotal(total)
                .score(submission.getTotalScore())
                .isGraded(submission.getTotalScore() != null)
                .teacherFeedback(submission.getTeacherFeedback())
                .build();
    }

    private TestCaseResultDto mapTestCaseResult(TestCaseResultEntity result) {
        boolean isPublic = result.getTestCase() != null
                && Boolean.TRUE.equals(result.getTestCase().getIsPublic());
        TestCaseResultDto.TestCaseResultDtoBuilder builder = TestCaseResultDto.builder()
                .testCaseId(result.getTestCase() != null ? result.getTestCase().getId() : null)
                .isPublic(isPublic)
                .passed(result.getPassed())
                .executionTimeMs(result.getExecutionTimeMs())
                .memoryUsedMb(result.getMemoryUsedMb());

        // Hidden test cases: don't reveal IO data or detailed errors to the student.
        if (isPublic) {
            builder
                    .description(result.getTestCase().getDescription())
                    .inputData(result.getTestCase().getInputData())
                    .expectedOutput(result.getTestCase().getExpectedOutput())
                    .actualOutput(result.getActualOutput())
                    .errorMessage(result.getErrorMessage());
        }
        return builder.build();
    }
}
