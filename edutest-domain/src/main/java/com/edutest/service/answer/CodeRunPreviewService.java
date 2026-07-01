package com.edutest.service.answer;

import com.edutest.dto.RunStatusDto;
import com.edutest.persistence.entity.assignment.AssignmentEntity;
import com.edutest.persistence.entity.assignment.AssignmentType;
import com.edutest.persistence.entity.code.CodeSubmissionEntity;
import com.edutest.persistence.entity.test.TestAttemptEntity;
import com.edutest.persistence.repository.CodeSubmissionJpaRepository;
import com.edutest.service.codeexecution.AsyncCodeRunService;
import com.edutest.service.codeexecution.CodeRunJobRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class CodeRunPreviewService {

    private final AttemptAssignmentLoader loader;
    private final CodeSubmissionJpaRepository codeSubmissionRepository;
    private final AsyncCodeRunService asyncCodeRunService;
    private final CodeRunJobRegistry runJobRegistry;

    /**
     * Kick off asynchronous preview execution.
     *
     * <p>Returns immediately with PENDING status; the worker thread runs Docker and
     * updates the registry. Frontend polls {@link #getRunStatus} for completion.
     *
     * <p>If a run is already pending for this submission, the new request replaces it
     * (last click wins). The previous worker continues but its result is discarded.
     */
    public RunStatusDto runCode(Long testId, Long attemptId, Long assignmentId, Long studentId) {
        TestAttemptEntity attempt = loader.getAttemptForStudent(testId, attemptId, studentId);
        loader.assertInProgress(attempt);

        AssignmentEntity assignment = loader.getAssignmentForTest(testId, assignmentId);
        if (assignment.getType() != AssignmentType.CODING) {
            throw new IllegalArgumentException("runCode is only valid for CODING assignments");
        }

        CodeSubmissionEntity submission = codeSubmissionRepository
                .findByTestAttemptIdAndAssignmentId(attemptId, assignmentId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No saved code for this assignment yet. Save your code first."));

        Long submissionId = submission.getId();
        runJobRegistry.markPending(submissionId);
        try {
            asyncCodeRunService.executeAsync(submissionId);
        } catch (TaskRejectedException e) {
            runJobRegistry.markFailed(submissionId,
                    "Serwer jest chwilowo przeciążony — spróbuj uruchomić testy ponownie za chwilę.");
        }

        return runJobRegistry.getStatus(submissionId);
    }

    /**
     * Polled by the frontend after triggering {@link #runCode}.
     * Returns the current state of the most recent preview job for this submission.
     */
    public RunStatusDto getRunStatus(Long testId, Long attemptId, Long assignmentId, Long studentId) {
        TestAttemptEntity attempt = loader.getAttemptForStudent(testId, attemptId, studentId);
        AssignmentEntity assignment = loader.getAssignmentForTest(testId, assignmentId);

        if (assignment.getType() != AssignmentType.CODING) {
            throw new IllegalArgumentException("getRunStatus is only valid for CODING assignments");
        }

        CodeSubmissionEntity submission = codeSubmissionRepository
                .findByTestAttemptIdAndAssignmentId(attemptId, assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Submission not found"));

        return runJobRegistry.getStatus(submission.getId());
    }
}
