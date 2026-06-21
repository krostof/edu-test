package com.edutest.service.answer;

import com.edutest.dto.AnswerDto;
import com.edutest.dto.RunStatusDto;
import com.edutest.dto.SubmitAnswerRequestDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnswerSubmissionService {

    private final AnswerCommandService commandService;
    private final AnswerQueryService queryService;
    private final CodeRunPreviewService codeRunPreviewService;

    @Transactional
    public AnswerDto submitAnswer(Long testId, Long attemptId, Long assignmentId, Long studentId, SubmitAnswerRequestDto request) {
        return commandService.submitAnswer(testId, attemptId, assignmentId, studentId, request);
    }

    @Transactional(readOnly = true)
    public Optional<AnswerDto> getAnswer(Long testId, Long attemptId, Long assignmentId, Long studentId) {
        return queryService.getAnswer(testId, attemptId, assignmentId, studentId);
    }

    @Transactional(readOnly = true)
    public List<AnswerDto> getAllAnswers(Long testId, Long attemptId, Long studentId) {
        return queryService.getAllAnswers(testId, attemptId, studentId);
    }

    @Transactional(readOnly = true)
    public RunStatusDto runCode(Long testId, Long attemptId, Long assignmentId, Long studentId) {
        return codeRunPreviewService.runCode(testId, attemptId, assignmentId, studentId);
    }

    @Transactional(readOnly = true)
    public RunStatusDto getRunStatus(Long testId, Long attemptId, Long assignmentId, Long studentId) {
        return codeRunPreviewService.getRunStatus(testId, attemptId, assignmentId, studentId);
    }
}
