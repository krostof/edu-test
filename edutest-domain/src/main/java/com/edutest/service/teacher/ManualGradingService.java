package com.edutest.service.teacher;

import com.edutest.dto.AnswerReviewDto;
import com.edutest.dto.GradeAnswerRequestDto;
import com.edutest.event.AnswerGradedEvent;
import com.edutest.persistence.entity.assignment.AssignmentEntity;
import com.edutest.persistence.entity.assignment.AssignmentType;
import com.edutest.persistence.entity.assignment.common.AssignmentAnswerEntity;
import com.edutest.persistence.entity.code.CodeSubmissionEntity;
import com.edutest.persistence.entity.test.TestAttemptEntity;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles teacher's manual grading of student answers.
 *
 * Despite living in the {@code teacher} package, this covers all assignment types
 * that need (or admit) manual review:
 *  - {@code OPEN_QUESTION} — typically the only type that requires manual grading
 *  - {@code CODING} — auto-scored at submit, but teacher can override the score and
 *    add written feedback (e.g., "good logic, but ignored edge case for empty input")
 *  - {@code SINGLE_CHOICE} / {@code MULTIPLE_CHOICE} — auto-graded; manual override
 *    rare but supported (e.g., to compensate for a bad question)
 *
 * Auto-grading at test submission lives in {@code TestSubmissionService.autoGradeAllAnswers}.
 *
 * Publishes {@link com.edutest.event.AnswerGradedEvent} after every successful grade.
 * This is a primitive fact ("this answer was graded") — derived events like
 * "attempt fully graded" come from {@code AttemptGradingStateTracker}.
 */
@Service
@RequiredArgsConstructor
public class ManualGradingService {

    private final TestAttemptJpaRepository testAttemptRepository;
    private final AssignmentJpaRepository assignmentRepository;
    private final AssignmentAnswerJpaRepository answerRepository;
    private final CodeSubmissionJpaRepository codeSubmissionRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final AnswerReviewDtoMapper reviewDtoMapper;

    @Transactional(readOnly = true)
    public AnswerReviewDto getAnswerForReview(Long testId, Long attemptId, Long assignmentId) {
        TestAttemptEntity attempt = testAttemptRepository.findByIdWithTestAndStudent(attemptId)
                .orElseThrow(() -> new IllegalArgumentException("Test attempt not found"));

        if (!attempt.getTestEntity().getId().equals(testId)) {
            throw new IllegalArgumentException("Test attempt does not belong to this test");
        }

        AssignmentEntity assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Assignment not found"));

        if (!assignment.getTestEntity().getId().equals(testId)) {
            throw new IllegalArgumentException("Assignment does not belong to this test");
        }

        UserEntity student = attempt.getStudent();
        AssignmentType type = assignment.getType();

        if (type == AssignmentType.CODING) {
            CodeSubmissionEntity submission = codeSubmissionRepository
                    .findByTestAttemptIdAndAssignmentId(attemptId, assignmentId)
                    .orElse(null);
            return reviewDtoMapper.buildCodingReviewDto(assignment, attempt, student, submission);
        } else {
            AssignmentAnswerEntity answer = answerRepository
                    .findByTestAttemptIdAndAssignmentId(attemptId, assignmentId)
                    .orElse(null);
            return reviewDtoMapper.buildAnswerReviewDto(assignment, attempt, student, answer);
        }
    }

    @Transactional
    public AnswerReviewDto gradeAnswer(Long testId, Long attemptId, Long assignmentId, GradeAnswerRequestDto request) {
        TestAttemptEntity attempt = testAttemptRepository.findByIdWithTestAndStudent(attemptId)
                .orElseThrow(() -> new IllegalArgumentException("Test attempt not found"));

        if (!attempt.getTestEntity().getId().equals(testId)) {
            throw new IllegalArgumentException("Test attempt does not belong to this test");
        }

        AssignmentEntity assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Assignment not found"));

        if (!assignment.getTestEntity().getId().equals(testId)) {
            throw new IllegalArgumentException("Assignment does not belong to this test");
        }

        // Validate score range
        if (request.getScore() == null) {
            throw new IllegalArgumentException("Score is required");
        }
        if (request.getScore() < 0) {
            throw new IllegalArgumentException("Score cannot be negative");
        }
        if (request.getScore() > assignment.getPoints()) {
            throw new IllegalArgumentException("Score cannot exceed max points (" + assignment.getPoints() + ")");
        }

        AssignmentType type = assignment.getType();

        if (type == AssignmentType.CODING) {
            CodeSubmissionEntity submission = codeSubmissionRepository
                    .findByTestAttemptIdAndAssignmentId(attemptId, assignmentId)
                    .orElseThrow(() -> new IllegalArgumentException("Code submission not found"));

            submission.setTotalScore(request.getScore());
            submission.setTeacherFeedback(request.getFeedback());
            codeSubmissionRepository.save(submission);

            recalculateAttemptScore(attempt);

            publishAnswerGraded(attempt, assignment);

            return reviewDtoMapper.buildCodingReviewDto(assignment, attempt, attempt.getStudent(), submission);
        } else {
            AssignmentAnswerEntity answer = answerRepository
                    .findByTestAttemptIdAndAssignmentId(attemptId, assignmentId)
                    .orElseThrow(() -> new IllegalArgumentException("Answer not found"));

            answer.grade(request.getScore(), request.getFeedback());
            answerRepository.save(answer);

            recalculateAttemptScore(attempt);

            publishAnswerGraded(attempt, assignment);

            return reviewDtoMapper.buildAnswerReviewDto(assignment, attempt, attempt.getStudent(), answer);
        }
    }

    /**
     * Primitive fact: this answer was just graded. We don't track whether the attempt
     * is now fully graded — that's {@code AttemptGradingStateTracker}'s job.
     */
    private void publishAnswerGraded(TestAttemptEntity attempt, AssignmentEntity assignment) {
        eventPublisher.publishEvent(new AnswerGradedEvent(
                attempt.getId(),
                attempt.getTestEntity().getId(),
                attempt.getStudent().getId(),
                assignment.getId()
        ));
    }

    private void recalculateAttemptScore(TestAttemptEntity attempt) {
        Float answerScores = answerRepository.sumScoresByTestAttemptId(attempt.getId());
        Float codeScores = codeSubmissionRepository.sumScoresByTestAttemptId(attempt.getId());

        float total = 0f;
        if (answerScores != null) total += answerScores;
        if (codeScores != null) total += codeScores;

        attempt.setScore(total);
        testAttemptRepository.save(attempt);
    }
}
