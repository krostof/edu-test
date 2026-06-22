package com.edutest.service.answer;

import com.edutest.dto.TestSubmissionResultDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AsyncTestSubmissionServiceTest {

    @Mock
    private TestSubmissionService testSubmissionService;

    private SubmitJobRegistry registry;
    private AsyncTestSubmissionService asyncTestSubmissionService;

    @BeforeEach
    void setUp() {
        registry = new SubmitJobRegistry();
        asyncTestSubmissionService = new AsyncTestSubmissionService(testSubmissionService, registry);
    }

    @Test
    @DisplayName("Happy path: marks DONE with the submission result")
    void happyPath() {
        TestSubmissionResultDto result = TestSubmissionResultDto.create(10L, 1L, null, 5f, 10f, 1, 0);
        when(testSubmissionService.submitTestAttempt(1L, 10L, 100L)).thenReturn(result);

        registry.markPending(10L);
        asyncTestSubmissionService.executeAsync(1L, 10L, 100L);

        assertThat(registry.getStatus(10L).getStatus()).isEqualTo("DONE");
        assertThat(registry.getStatus(10L).getResult()).isSameAs(result);
        verify(testSubmissionService, times(1)).submitTestAttempt(1L, 10L, 100L);
    }

    @Test
    @DisplayName("Optimistic lock then success: retries and marks DONE")
    void retriesOnOptimisticLockThenSucceeds() {
        TestSubmissionResultDto result = TestSubmissionResultDto.create(10L, 1L, null, 5f, 10f, 1, 0);
        when(testSubmissionService.submitTestAttempt(1L, 10L, 100L))
                .thenThrow(new ObjectOptimisticLockingFailureException("row stale", null))
                .thenReturn(result);

        registry.markPending(10L);
        asyncTestSubmissionService.executeAsync(1L, 10L, 100L);

        assertThat(registry.getStatus(10L).getStatus()).isEqualTo("DONE");
        verify(testSubmissionService, times(2)).submitTestAttempt(1L, 10L, 100L);
    }

    @Test
    @DisplayName("Optimistic lock exhausts retries: marks FAILED with concurrent-edit message")
    void marksFailedWhenRetriesExhausted() {
        when(testSubmissionService.submitTestAttempt(1L, 10L, 100L))
                .thenThrow(new ObjectOptimisticLockingFailureException("row stale", null));

        registry.markPending(10L);
        asyncTestSubmissionService.executeAsync(1L, 10L, 100L);

        assertThat(registry.getStatus(10L).getStatus()).isEqualTo("FAILED");
        assertThat(registry.getStatus(10L).getError()).contains("concurrent edit");
        verify(testSubmissionService, times(3)).submitTestAttempt(1L, 10L, 100L);
    }

    @Test
    @DisplayName("Non-recoverable exception: marks FAILED with the exception message, no retry")
    void marksFailedOnGenericException() {
        when(testSubmissionService.submitTestAttempt(1L, 10L, 100L))
                .thenThrow(new IllegalStateException("Test attempt is already completed"));

        registry.markPending(10L);
        asyncTestSubmissionService.executeAsync(1L, 10L, 100L);

        assertThat(registry.getStatus(10L).getStatus()).isEqualTo("FAILED");
        assertThat(registry.getStatus(10L).getError()).isEqualTo("Test attempt is already completed");
        verify(testSubmissionService, times(1)).submitTestAttempt(1L, 10L, 100L);
    }
}
