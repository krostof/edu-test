package com.edutest.service.assignmentservice;

import com.edutest.domain.assignment.Assignment;
import com.edutest.domain.assignment.coding.CodingAssignment;
import com.edutest.domain.assignment.coding.TestCase;
import com.edutest.domain.assignment.multiplechoice.MultipleChoiceAssignment;
import com.edutest.domain.assignment.singlechoice.SingleChoiceAssignment;
import com.edutest.domain.assignment.openquestion.OpenQuestionAssignment;
import com.edutest.domain.assignment.common.ChoiceOption;
import com.edutest.domain.test.Test;
import com.edutest.persistence.entity.assignment.AssignmentEntity;
import com.edutest.persistence.entity.test.TestEntity;
import com.edutest.persistence.repository.AssignmentJpaRepository;
import com.edutest.persistence.repository.TestAttemptJpaRepository;
import com.edutest.persistence.repository.TestRepository;
import com.edutest.util.AssignmentEntityMapper;
import com.edutest.util.TestMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class AssignmentCommandService {

    private final AssignmentJpaRepository assignmentJpaRepository;
    private final AssignmentEntityMapper assignmentEntityMapper;
    private final TestRepository testRepository;
    private final TestMapper testMapper;
    private final AssignmentQueryService assignmentQueryService;
    private final AssignmentDomainMapper assignmentDomainMapper;
    private final TestAttemptJpaRepository testAttemptJpaRepository;

    public SingleChoiceAssignment createSingleChoiceAssignment(Long testId, String title, String description,
                                                             Float points, List<ChoiceOption> options) {
        log.info("Creating single choice assignment: title={}, testId={}", title, testId);

        Test test = getTestById(testId);
        validateAssignmentCreation(test, title);

        Integer orderNumber = getNextOrderNumber(testId);

        SingleChoiceAssignment assignment = assignmentDomainMapper.newSingleChoice(
                testId, title, description, points, orderNumber, options);

        validateAssignment(assignment);
        Assignment savedAssignment = persistAssignment(assignment);

        log.info("Single choice assignment created with id={}", savedAssignment.getId());
        return (SingleChoiceAssignment) savedAssignment;
    }

    public MultipleChoiceAssignment createMultipleChoiceAssignment(Long testId, String title, String description,
                                                                 Float points, List<ChoiceOption> options,
                                                                 boolean randomizeOptions, boolean partialScoring,
                                                                 boolean penaltyForWrong) {
        log.info("Creating multiple choice assignment: title={}, testId={}", title, testId);

        Test test = getTestById(testId);
        validateAssignmentCreation(test, title);

        Integer orderNumber = getNextOrderNumber(testId);

        MultipleChoiceAssignment assignment = assignmentDomainMapper.newMultipleChoice(
                testId, title, description, points, orderNumber, options,
                randomizeOptions, partialScoring, penaltyForWrong);

        validateAssignment(assignment);
        Assignment savedAssignment = persistAssignment(assignment);

        log.info("Multiple choice assignment created with id={}", savedAssignment.getId());
        return (MultipleChoiceAssignment) savedAssignment;
    }

    public OpenQuestionAssignment createOpenQuestionAssignment(Long testId, String title, String description,
                                                             Float points, Integer maxLength, Integer minLength,
                                                             boolean attachmentsAllowed) {
        log.info("Creating open question assignment: title={}, testId={}", title, testId);

        Test test = getTestById(testId);
        validateAssignmentCreation(test, title);

        Integer orderNumber = getNextOrderNumber(testId);

        OpenQuestionAssignment assignment = assignmentDomainMapper.newOpenQuestion(
                testId, title, description, points, orderNumber, attachmentsAllowed);

        validateAssignment(assignment);
        Assignment savedAssignment = persistAssignment(assignment);

        log.info("Open question assignment created with id={}", savedAssignment.getId());
        return (OpenQuestionAssignment) savedAssignment;
    }

    public CodingAssignment createCodingAssignment(Long testId, String title, String description, Float points,
                                                 Integer timeLimitMs, Integer memoryLimitMb, String allowedLanguages,
                                                 String starterCode, String solutionTemplate, List<TestCase> testCases) {
        log.info("Creating coding assignment: title={}, testId={}", title, testId);

        Test test = getTestById(testId);
        validateAssignmentCreation(test, title);

        Integer orderNumber = getNextOrderNumber(testId);

        CodingAssignment assignment = assignmentDomainMapper.newCoding(
                testId, title, description, points, orderNumber, timeLimitMs, memoryLimitMb,
                allowedLanguages, starterCode, solutionTemplate, testCases);

        validateAssignment(assignment);
        Assignment savedAssignment = persistAssignment(assignment);

        log.info("Coding assignment created with id={}", savedAssignment.getId());
        return (CodingAssignment) savedAssignment;
    }

    public Assignment updateAssignment(Long id, String title, String description, Float points) {
        log.info("Updating assignment: id={}", id);

        Assignment assignment = assignmentQueryService.findById(id);

        if (points != null && !points.equals(assignment.getPoints())) {
            if (!testAttemptJpaRepository.findInProgressByTestId(assignment.getTestId()).isEmpty()) {
                throw new IllegalStateException("Cannot change assignment points while students are taking the test");
            }
        }

        applyCommonUpdates(assignment, title, description, points);
        validateAssignment(assignment);
        Assignment updatedAssignment = persistAssignment(assignment);

        log.info("Assignment updated successfully with id={}", updatedAssignment.getId());
        return updatedAssignment;
    }

    public CodingAssignment updateCodingAssignment(Long id, String title, String description, Float points,
                                                   Integer timeLimitMs, Integer memoryLimitMb,
                                                   String allowedLanguages, String starterCode,
                                                   String solutionTemplate, List<TestCase> testCases) {
        log.info("Updating coding assignment: id={}", id);

        Assignment assignment = assignmentQueryService.findById(id);
        if (!(assignment instanceof CodingAssignment coding)) {
            throw new IllegalArgumentException("Assignment " + id + " is not a coding assignment");
        }

        boolean scoringCriteriaChange =
                (points != null && !points.equals(coding.getPoints())) ||
                testCases != null ||
                (timeLimitMs != null && !timeLimitMs.equals(coding.getTimeLimitMs())) ||
                (memoryLimitMb != null && !memoryLimitMb.equals(coding.getMemoryLimitMb())) ||
                (allowedLanguages != null && !allowedLanguages.equals(coding.getAllowedLanguages()));

        if (scoringCriteriaChange &&
                !testAttemptJpaRepository.findInProgressByTestId(coding.getTestId()).isEmpty()) {
            throw new IllegalStateException("Cannot change scoring criteria while students are taking the test");
        }

        applyCommonUpdates(coding, title, description, points);

        if (timeLimitMs != null) {
            coding.setTimeLimitMs(timeLimitMs);
        }
        if (memoryLimitMb != null) {
            coding.setMemoryLimitMb(memoryLimitMb);
        }
        if (allowedLanguages != null) {
            coding.setAllowedLanguages(allowedLanguages);
        }
        if (starterCode != null) {
            coding.setStarterCode(starterCode);
        }
        if (solutionTemplate != null) {
            coding.setSolutionTemplate(solutionTemplate);
        }
        if (testCases != null) {
            coding.setTestCases(testCases);
        }
        coding.setUpdatedAt(LocalDateTime.now());

        validateAssignment(coding);
        CodingAssignment updated = (CodingAssignment) persistAssignment(coding);

        log.info("Coding assignment updated successfully with id={}", updated.getId());
        return updated;
    }

    private void applyCommonUpdates(Assignment assignment, String title, String description, Float points) {
        if (title != null && !title.equals(assignment.getTitle())) {
            if (assignmentJpaRepository.existsByTestEntityIdAndTitle(assignment.getTestId(), title)) {
                throw new IllegalArgumentException("Assignment with title '" + title + "' already exists in this test");
            }
            assignment.updateTitle(title);
        }

        if (description != null) {
            assignment.updateDescription(description);
        }

        if (points != null) {
            assignment.updatePoints(points);
        }
    }

    public void deleteAssignment(Long id) {
        log.info("Soft-deleting assignment with id: {}", id);

        Assignment assignment = assignmentQueryService.findById(id);

        Test test = getTestById(assignment.getTestId());
        if (test.isActive()) {
            throw new IllegalStateException("Cannot delete assignments from active tests");
        }

        if (!testAttemptJpaRepository.findInProgressByTestId(assignment.getTestId()).isEmpty()) {
            throw new IllegalStateException("Cannot delete assignments while students are taking the test");
        }

        AssignmentEntity entity = assignmentJpaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Assignment not found with id: " + id));
        entity.setDeletedAt(LocalDateTime.now());
        assignmentJpaRepository.save(entity);
        log.info("Assignment {} soft-deleted successfully", id);
    }

    public Assignment moveAssignment(Long id, Integer newOrderNumber) {
        log.info("Moving assignment {} to order {}", id, newOrderNumber);

        Assignment assignment = assignmentQueryService.findById(id);

        if (assignmentJpaRepository.existsByTestEntityIdAndOrderNumber(assignment.getTestId(), newOrderNumber)) {
            throw new IllegalArgumentException("Order number " + newOrderNumber + " is already taken in this test");
        }

        assignment.setOrderNumber(newOrderNumber);
        assignment.setUpdatedAt(LocalDateTime.now());

        Assignment updatedAssignment = persistAssignment(assignment);
        log.info("Assignment moved successfully");

        return updatedAssignment;
    }

    public Assignment duplicateAssignment(Long id) {
        log.info("Duplicating assignment with id: {}", id);

        Assignment original = assignmentQueryService.findById(id);
        Integer newOrderNumber = getNextOrderNumber(original.getTestId());

        Assignment duplicate = assignmentDomainMapper.toDuplicate(original, newOrderNumber);
        Assignment savedDuplicate = persistAssignment(duplicate);

        log.info("Assignment duplicated successfully with new id={}", savedDuplicate.getId());
        return savedDuplicate;
    }

    private Test getTestById(Long testId) {
        return testRepository.findById(testId)
                .map(testMapper::toDomain)
                .orElseThrow(() -> new IllegalArgumentException("Test not found with id: " + testId));
    }

    private void validateAssignmentCreation(Test test, String title) {
        if (assignmentJpaRepository.existsByTestEntityIdAndTitle(test.getId(), title)) {
            throw new IllegalArgumentException("Assignment with title '" + title + "' already exists in this test");
        }
    }

    private void validateAssignment(Assignment assignment) {
        if (!assignment.isValid()) {
            throw new IllegalArgumentException("Assignment validation failed: invalid title or points");
        }

        if (assignment instanceof SingleChoiceAssignment || assignment instanceof MultipleChoiceAssignment) {
            validateChoiceOptions(assignment);
        }
    }

    private void validateChoiceOptions(Assignment assignment) {
        if (assignment instanceof SingleChoiceAssignment single) {
            List<ChoiceOption> options = single.getOptions();
            if (options == null || options.isEmpty()) {
                throw new IllegalArgumentException("Single choice assignment must have at least one option");
            }

            long correctCount = options.stream().mapToLong(opt -> opt.isCorrect() ? 1 : 0).sum();
            if (correctCount != 1) {
                throw new IllegalArgumentException("Single choice assignment must have exactly one correct option");
            }
        } else if (assignment instanceof MultipleChoiceAssignment multiple) {
            List<ChoiceOption> options = multiple.getOptions();
            if (options == null || options.size() < 2) {
                throw new IllegalArgumentException("Multiple choice assignment must have at least two options");
            }

            long correctCount = options.stream().mapToLong(opt -> opt.isCorrect() ? 1 : 0).sum();
            if (correctCount == 0) {
                throw new IllegalArgumentException("Multiple choice assignment must have at least one correct option");
            }
        }
    }

    private Integer getNextOrderNumber(Long testId) {
        Integer maxOrder = assignmentJpaRepository.getMaxOrderNumberByTestId(testId);
        return maxOrder != null ? maxOrder + 1 : 1;
    }

    private Assignment persistAssignment(Assignment assignment) {
        TestEntity testEntity = assignment.getTestId() != null
                ? testRepository.getReferenceById(assignment.getTestId())
                : null;
        AssignmentEntity savedEntity = assignmentJpaRepository.save(assignmentEntityMapper.toEntity(assignment, testEntity));
        return assignmentEntityMapper.toDomain(savedEntity);
    }

}
