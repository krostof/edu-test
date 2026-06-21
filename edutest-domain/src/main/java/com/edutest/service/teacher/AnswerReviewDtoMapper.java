package com.edutest.service.teacher;

import com.edutest.dto.AnswerReviewDto;
import com.edutest.dto.ChoiceOptionDto;
import com.edutest.dto.TestCaseResultDto;
import com.edutest.persistence.entity.test.TestCaseResultEntity;
import com.edutest.persistence.entity.assignment.AssignmentEntity;
import com.edutest.persistence.entity.assignment.AssignmentType;
import com.edutest.persistence.entity.assignment.common.AssignmentAnswerEntity;
import com.edutest.persistence.entity.assignment.common.ChoiceOptionEntity;
import com.edutest.persistence.entity.assignment.multiplechoice.MultipleChoiceAnswerEntity;
import com.edutest.persistence.entity.assignment.openquestion.OpenQuestionAnswerEntity;
import com.edutest.persistence.entity.assignment.openquestion.OpenQuestionAssignmentEntity;
import com.edutest.persistence.entity.assignment.singlechoice.SingleChoiceAnswerEntity;
import com.edutest.persistence.entity.code.CodeSubmissionEntity;
import com.edutest.persistence.entity.test.TestAttemptEntity;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.repository.ChoiceOptionJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class AnswerReviewDtoMapper {

    private final ChoiceOptionJpaRepository choiceOptionRepository;

    public AnswerReviewDto buildAnswerReviewDto(
            AssignmentEntity assignment,
            TestAttemptEntity attempt,
            UserEntity student,
            AssignmentAnswerEntity answer) {

        AnswerReviewDto.AnswerReviewDtoBuilder builder = AnswerReviewDto.builder()
                .attemptId(attempt.getId())
                .assignmentId(assignment.getId())
                .assignmentTitle(assignment.getTitle())
                .assignmentType(assignment.getType().name())
                .assignmentDescription(assignment.getDescription())
                .maxPoints(assignment.getPoints().floatValue())
                .studentId(student.getId())
                .studentName(student.getFirstName() + " " + student.getLastName());

        if (answer != null) {
            builder.answerId(answer.getId())
                    .answeredAt(answer.getAnsweredAt())
                    .score(answer.getScore())
                    .isGraded(answer.getIsGraded())
                    .teacherFeedback(answer.getTeacherFeedback());

            switch (assignment.getType()) {
                case SINGLE_CHOICE -> {
                    SingleChoiceAnswerEntity singleAnswer = (SingleChoiceAnswerEntity) answer;

                    builder.selectedOptionId(singleAnswer.getSelectedOptionId());

                    List<ChoiceOptionEntity> options = choiceOptionRepository
                            .findByAssignmentIdOrderByOrderNumber(assignment.getId());
                    builder.options(mapOptions(options));
                    builder.correctOptionIds(options.stream()
                            .filter(ChoiceOptionEntity::isCorrectAnswer)
                            .map(ChoiceOptionEntity::getId)
                            .collect(Collectors.toList()));
                }
                case MULTIPLE_CHOICE -> {
                    MultipleChoiceAnswerEntity multiAnswer = (MultipleChoiceAnswerEntity) answer;

                    builder.selectedOptionIds(multiAnswer.getSelectedOptionIds());

                    List<ChoiceOptionEntity> options = choiceOptionRepository
                            .findByAssignmentIdOrderByOrderNumber(assignment.getId());
                    builder.options(mapOptions(options));
                    builder.correctOptionIds(options.stream()
                            .filter(ChoiceOptionEntity::isCorrectAnswer)
                            .map(ChoiceOptionEntity::getId)
                            .collect(Collectors.toList()));
                }
                case OPEN_QUESTION -> {
                    OpenQuestionAnswerEntity openAnswer = (OpenQuestionAnswerEntity) answer;
                    OpenQuestionAssignmentEntity openAssignment = (OpenQuestionAssignmentEntity) assignment;

                    builder.answerText(openAnswer.getAnswerText());
                    builder.sampleAnswer(openAssignment.getSampleAnswer());
                    builder.gradingRubric(openAssignment.getGradingRubric());
                }
            }
        } else {
            builder.isGraded(false);

            // Still provide assignment info even if not answered
            if (assignment.getType() == AssignmentType.OPEN_QUESTION) {
                OpenQuestionAssignmentEntity openAssignment = (OpenQuestionAssignmentEntity) assignment;
                builder.sampleAnswer(openAssignment.getSampleAnswer());
                builder.gradingRubric(openAssignment.getGradingRubric());
            } else if (assignment.getType() == AssignmentType.SINGLE_CHOICE ||
                    assignment.getType() == AssignmentType.MULTIPLE_CHOICE) {
                List<ChoiceOptionEntity> options = choiceOptionRepository
                        .findByAssignmentIdOrderByOrderNumber(assignment.getId());
                builder.options(mapOptions(options));
                builder.correctOptionIds(options.stream()
                        .filter(ChoiceOptionEntity::isCorrectAnswer)
                        .map(ChoiceOptionEntity::getId)
                        .collect(Collectors.toList()));
            }
        }

        return builder.build();
    }

    public AnswerReviewDto buildCodingReviewDto(
            AssignmentEntity assignment,
            TestAttemptEntity attempt,
            UserEntity student,
            CodeSubmissionEntity submission) {

        AnswerReviewDto.AnswerReviewDtoBuilder builder = AnswerReviewDto.builder()
                .attemptId(attempt.getId())
                .assignmentId(assignment.getId())
                .assignmentTitle(assignment.getTitle())
                .assignmentType(AssignmentType.CODING.name())
                .assignmentDescription(assignment.getDescription())
                .maxPoints(assignment.getPoints().floatValue())
                .studentId(student.getId())
                .studentName(student.getFirstName() + " " + student.getLastName());

        if (submission != null) {
            List<TestCaseResultEntity> results = submission.getTestCaseResults() != null
                    ? submission.getTestCaseResults() : List.of();
            List<TestCaseResultDto> resultDtos = results.stream()
                    .map(AnswerReviewDtoMapper::mapTestCaseResultForTeacher)
                    .collect(Collectors.toList());
            int passed = (int) results.stream()
                    .filter(r -> Boolean.TRUE.equals(r.getPassed()))
                    .count();

            builder.answerId(submission.getId())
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
                    .testCasesTotal(results.size())
                    .score(submission.getTotalScore())
                    .isGraded(submission.getTotalScore() != null)
                    .teacherFeedback(submission.getTeacherFeedback());
        } else {
            builder.isGraded(false);
        }

        return builder.build();
    }

    private static TestCaseResultDto mapTestCaseResultForTeacher(TestCaseResultEntity result) {
        boolean isPublic = result.getTestCase() != null
                && Boolean.TRUE.equals(result.getTestCase().getIsPublic());
        return TestCaseResultDto.builder()
                .testCaseId(result.getTestCase() != null ? result.getTestCase().getId() : null)
                .isPublic(isPublic)
                .description(result.getTestCase() != null ? result.getTestCase().getDescription() : null)
                .inputData(result.getTestCase() != null ? result.getTestCase().getInputData() : null)
                .expectedOutput(result.getTestCase() != null ? result.getTestCase().getExpectedOutput() : null)
                .actualOutput(result.getActualOutput())
                .passed(result.getPassed())
                .executionTimeMs(result.getExecutionTimeMs())
                .memoryUsedMb(result.getMemoryUsedMb())
                .errorMessage(result.getErrorMessage())
                .build();
    }

    private List<ChoiceOptionDto> mapOptions(List<ChoiceOptionEntity> options) {
        if (options == null) {
            return Collections.emptyList();
        }
        return options.stream()
                .map(opt -> ChoiceOptionDto.builder()
                        .id(opt.getId())
                        .optionText(opt.getOptionText())
                        .correct(opt.isCorrectAnswer())
                        .orderNumber(opt.getOrderNumber())
                        .explanation(opt.getExplanation())
                        .build())
                .collect(Collectors.toList());
    }
}
