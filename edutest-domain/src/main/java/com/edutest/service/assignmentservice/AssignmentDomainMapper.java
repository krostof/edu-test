package com.edutest.service.assignmentservice;

import com.edutest.domain.assignment.Assignment;
import com.edutest.domain.assignment.coding.CodingAssignment;
import com.edutest.domain.assignment.coding.TestCase;
import com.edutest.domain.assignment.common.ChoiceOption;
import com.edutest.domain.assignment.multiplechoice.MultipleChoiceAssignment;
import com.edutest.domain.assignment.openquestion.OpenQuestionAssignment;
import com.edutest.domain.assignment.singlechoice.SingleChoiceAssignment;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class AssignmentDomainMapper {

    public SingleChoiceAssignment newSingleChoice(Long testId, String title, String description,
                                                  Float points, Integer orderNumber, List<ChoiceOption> options) {
        LocalDateTime now = LocalDateTime.now();
        return SingleChoiceAssignment.builder()
                .testId(testId)
                .title(title)
                .description(description)
                .points(points)
                .orderNumber(orderNumber)
                .options(options)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    public MultipleChoiceAssignment newMultipleChoice(Long testId, String title, String description,
                                                      Float points, Integer orderNumber, List<ChoiceOption> options,
                                                      boolean randomizeOptions, boolean partialScoring,
                                                      boolean penaltyForWrong) {
        LocalDateTime now = LocalDateTime.now();
        return MultipleChoiceAssignment.builder()
                .testId(testId)
                .title(title)
                .description(description)
                .points(points)
                .orderNumber(orderNumber)
                .options(options)
                .randomizeOptions(randomizeOptions)
                .partialScoring(partialScoring)
                .penaltyForWrong(penaltyForWrong)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    public OpenQuestionAssignment newOpenQuestion(Long testId, String title, String description,
                                                  Float points, Integer orderNumber, boolean attachmentsAllowed) {
        LocalDateTime now = LocalDateTime.now();
        return (OpenQuestionAssignment) OpenQuestionAssignment.builder()
                .testId(testId)
                .title(title)
                .description(description)
                .points(points)
                .isAttachmentAllowed(attachmentsAllowed)
                .orderNumber(orderNumber)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    public CodingAssignment newCoding(Long testId, String title, String description, Float points,
                                      Integer orderNumber, Integer timeLimitMs, Integer memoryLimitMb,
                                      String allowedLanguages, String starterCode, String solutionTemplate,
                                      List<TestCase> testCases) {
        LocalDateTime now = LocalDateTime.now();
        return CodingAssignment.builder()
                .testId(testId)
                .title(title)
                .description(description)
                .points(points)
                .orderNumber(orderNumber)
                .timeLimitMs(timeLimitMs)
                .memoryLimitMb(memoryLimitMb)
                .allowedLanguages(allowedLanguages)
                .starterCode(starterCode)
                .solutionTemplate(solutionTemplate)
                .testCases(testCases)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    public Assignment toDuplicate(Assignment original, Integer newOrderNumber) {
        LocalDateTime now = LocalDateTime.now();
        if (original instanceof SingleChoiceAssignment single) {
            return single.toBuilder()
                    .id(null)
                    .version(null)
                    .title(single.getTitle() + " (Copy)")
                    .orderNumber(newOrderNumber)
                    .options(duplicateChoiceOptions(single.getOptions()))
                    .createdAt(now)
                    .updatedAt(now)
                    .build();
        } else if (original instanceof MultipleChoiceAssignment multiple) {
            return multiple.toBuilder()
                    .id(null)
                    .version(null)
                    .title(multiple.getTitle() + " (Copy)")
                    .orderNumber(newOrderNumber)
                    .options(duplicateChoiceOptions(multiple.getOptions()))
                    .createdAt(now)
                    .updatedAt(now)
                    .build();
        } else if (original instanceof OpenQuestionAssignment open) {
            return open.toBuilder()
                    .id(null)
                    .version(null)
                    .title(open.getTitle() + " (Copy)")
                    .orderNumber(newOrderNumber)
                    .createdAt(now)
                    .updatedAt(now)
                    .build();
        } else if (original instanceof CodingAssignment coding) {
            return coding.toBuilder()
                    .id(null)
                    .version(null)
                    .title(coding.getTitle() + " (Copy)")
                    .orderNumber(newOrderNumber)
                    .testCases(duplicateTestCases(coding.getTestCases()))
                    .createdAt(now)
                    .updatedAt(now)
                    .build();
        }

        throw new IllegalArgumentException("Unknown assignment type: " + original.getClass().getSimpleName());
    }

    private List<ChoiceOption> duplicateChoiceOptions(List<ChoiceOption> options) {
        if (options == null) {
            return List.of();
        }
        return options.stream()
                .map(opt -> ChoiceOption.builder()
                        .optionText(opt.getOptionText())
                        .correct(opt.isCorrect())
                        .orderNumber(opt.getOrderNumber())
                        .explanation(opt.getExplanation())
                        .build())
                .toList();
    }

    private List<TestCase> duplicateTestCases(List<TestCase> testCases) {
        if (testCases == null) {
            return List.of();
        }
        return testCases.stream()
                .map(tc -> TestCase.builder()
                        .inputData(tc.getInputData())
                        .expectedOutput(tc.getExpectedOutput())
                        .isPublic(tc.getIsPublic())
                        .description(tc.getDescription())
                        .weight(tc.getWeight())
                        .build())
                .toList();
    }
}
