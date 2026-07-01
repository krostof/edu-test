package com.edutest.service.codeexecution;

import com.edutest.dto.AnswerDto;
import com.edutest.persistence.entity.code.CodeSubmissionEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Bridges synchronous {@link CodeExecutionService} into the async + polling flow.
 *
 * <p>Loading (DB) and execution (Docker) are split: {@link PreviewSubmissionLoader}
 * reads + initializes the submission in a short transaction, then the container runs
 * here with NO DB connection held — a queued/slow run cannot exhaust the Hikari pool.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AsyncCodeRunService {

    private final CodeExecutionService codeExecutionService;
    private final PreviewSubmissionLoader submissionLoader;
    private final CodeRunJobRegistry registry;

    @Async("codeRunExecutor")
    public void executeAsync(Long submissionId) {
        CodeSubmissionEntity submission;
        try {
            submission = submissionLoader.loadInitialized(submissionId).orElse(null);
        } catch (Exception e) {
            log.error("Failed to load submission {} for preview: {}", submissionId, e.getMessage(), e);
            registry.markFailed(submissionId,
                    e.getMessage() != null ? e.getMessage() : "Failed to load submission");
            return;
        }
        if (submission == null) {
            registry.markFailed(submissionId, "Submission not found");
            return;
        }

        try {
            AnswerDto result = codeExecutionService.runPreview(submission);
            registry.markDone(submissionId, result);
        } catch (Exception e) {
            log.error("Async preview failed for submission {}: {}", submissionId, e.getMessage(), e);
            registry.markFailed(submissionId,
                    e.getMessage() != null ? e.getMessage() : "Unknown execution error");
        }
    }
}
