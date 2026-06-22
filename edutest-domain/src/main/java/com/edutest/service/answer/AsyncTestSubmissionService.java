package com.edutest.service.answer;

import com.edutest.dto.TestSubmissionResultDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Bridges synchronous {@link TestSubmissionService} into the async + polling flow
 * so a submit with many CODING questions doesn't block the HTTP request thread for
 * minutes (which would risk LB / proxy 504 timeouts).
 *
 * <p>Why a separate bean? {@code @Async} only takes effect through Spring proxies —
 * methods annotated with {@code @Async} must be called from a different bean than
 * the one defining them. The controller calls {@link #executeAsync} on this bean,
 * which Spring proxies and dispatches to the {@code submitGradingExecutor} pool.
 *
 * <p>Failures inside the worker are routed to {@link SubmitJobRegistry#markFailed}
 * — they do NOT propagate to the request thread (which has long since returned 202).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AsyncTestSubmissionService {

    // A late answer-save (frontend flushes the last answer right before submit) can bump an
    // answer row's version mid-grading, failing optimistic lock on flush. The submit transaction
    // rolls back fully, so a fresh retry reloads the now-committed row and succeeds.
    private static final int MAX_OPTIMISTIC_LOCK_RETRIES = 3;

    private final TestSubmissionService testSubmissionService;
    private final SubmitJobRegistry registry;

    @Async("submitGradingExecutor")
    public void executeAsync(Long testId, Long attemptId, Long studentId) {
        int tries = 0;
        while (true) {
            try {
                TestSubmissionResultDto result = testSubmissionService.submitTestAttempt(testId, attemptId, studentId);
                registry.markDone(attemptId, result);
                return;
            } catch (ObjectOptimisticLockingFailureException e) {
                tries++;
                if (tries >= MAX_OPTIMISTIC_LOCK_RETRIES) {
                    log.error("Async submit failed for attempt {} after {} retries: {}", attemptId, tries, e.getMessage(), e);
                    registry.markFailed(attemptId, "Grading failed due to a concurrent edit, please retry");
                    return;
                }
                log.warn("Optimistic lock on submit for attempt {} (try {}/{}), retrying", attemptId, tries, MAX_OPTIMISTIC_LOCK_RETRIES);
            } catch (Exception e) {
                log.error("Async submit failed for attempt {}: {}", attemptId, e.getMessage(), e);
                registry.markFailed(attemptId,
                        e.getMessage() != null ? e.getMessage() : "Unknown grading error");
                return;
            }
        }
    }
}
