package com.edutest.service.assignmentservice;

import com.edutest.domain.assignment.Assignment;
import com.edutest.domain.assignment.AssignmentType;
import com.edutest.domain.assignment.ValidationResult;
import com.edutest.domain.assignment.coding.CodingAssignment;
import com.edutest.domain.assignment.coding.TestCase;
import com.edutest.domain.assignment.multiplechoice.MultipleChoiceAssignment;
import com.edutest.domain.assignment.singlechoice.SingleChoiceAssignment;
import com.edutest.domain.assignment.openquestion.OpenQuestionAssignment;
import com.edutest.domain.assignment.common.ChoiceOption;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class AssignmentService {

    private final AssignmentCommandService commandService;
    private final AssignmentQueryService queryService;

    public SingleChoiceAssignment createSingleChoiceAssignment(Long testId, String title, String description,
                                                             Float points, List<ChoiceOption> options) {
        return commandService.createSingleChoiceAssignment(testId, title, description, points, options);
    }

    public MultipleChoiceAssignment createMultipleChoiceAssignment(Long testId, String title, String description,
                                                                 Float points, List<ChoiceOption> options,
                                                                 boolean randomizeOptions, boolean partialScoring,
                                                                 boolean penaltyForWrong) {
        return commandService.createMultipleChoiceAssignment(testId, title, description, points, options,
                randomizeOptions, partialScoring, penaltyForWrong);
    }

    public OpenQuestionAssignment createOpenQuestionAssignment(Long testId, String title, String description,
                                                             Float points, Integer maxLength, Integer minLength,
                                                             boolean attachmentsAllowed) {
        return commandService.createOpenQuestionAssignment(testId, title, description, points, maxLength, minLength,
                attachmentsAllowed);
    }

    public CodingAssignment createCodingAssignment(Long testId, String title, String description, Float points,
                                                 Integer timeLimitMs, Integer memoryLimitMb, String allowedLanguages,
                                                 String starterCode, String solutionTemplate, List<TestCase> testCases) {
        return commandService.createCodingAssignment(testId, title, description, points, timeLimitMs, memoryLimitMb,
                allowedLanguages, starterCode, solutionTemplate, testCases);
    }

    @Transactional(readOnly = true)
    public Assignment findById(Long id) {
        return queryService.findById(id);
    }

    @Transactional(readOnly = true)
    public List<Assignment> findByTestId(Long testId) {
        return queryService.findByTestId(testId);
    }

    @Transactional(readOnly = true)
    public List<Assignment> findByTestIdAndType(Long testId, AssignmentType type) {
        return queryService.findByTestIdAndType(testId, type);
    }

    @Transactional(readOnly = true)
    public Page<Assignment> findByType(AssignmentType type, Pageable pageable) {
        return queryService.findByType(type, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Assignment> searchAssignments(String searchTerm, Pageable pageable) {
        return queryService.searchAssignments(searchTerm, pageable);
    }

    public Assignment updateAssignment(Long id, String title, String description, Float points) {
        return commandService.updateAssignment(id, title, description, points);
    }

    public CodingAssignment updateCodingAssignment(Long id, String title, String description, Float points,
                                                   Integer timeLimitMs, Integer memoryLimitMb,
                                                   String allowedLanguages, String starterCode,
                                                   String solutionTemplate, List<TestCase> testCases) {
        return commandService.updateCodingAssignment(id, title, description, points, timeLimitMs, memoryLimitMb,
                allowedLanguages, starterCode, solutionTemplate, testCases);
    }

    public void deleteAssignment(Long id) {
        commandService.deleteAssignment(id);
    }

    public Assignment moveAssignment(Long id, Integer newOrderNumber) {
        return commandService.moveAssignment(id, newOrderNumber);
    }

    public Assignment duplicateAssignment(Long id) {
        return commandService.duplicateAssignment(id);
    }

    @Transactional(readOnly = true)
    public ValidationResult validateAnswer(Long assignmentId, String answer) {
        return queryService.validateAnswer(assignmentId, answer);
    }

    @Transactional(readOnly = true)
    public Float calculateScore(Long assignmentId, String answer) {
        return queryService.calculateScore(assignmentId, answer);
    }

    @Transactional(readOnly = true)
    public long countByTestId(Long testId) {
        return queryService.countByTestId(testId);
    }

    @Transactional(readOnly = true)
    public Float getTotalPointsByTestId(Long testId) {
        return queryService.getTotalPointsByTestId(testId);
    }

    @Transactional(readOnly = true)
    public long countByType(AssignmentType type) {
        return queryService.countByType(type);
    }
}
