package com.edutest.service.answer;

import com.edutest.dto.AnswerDto;
import com.edutest.persistance.entity.assigment.AssignmentEntity;
import com.edutest.persistance.entity.assigment.AssignmentType;
import com.edutest.persistance.entity.assigment.common.AssignmentAnswerEntity;
import com.edutest.persistance.entity.code.CodeSubmissionEntity;
import com.edutest.persistance.repository.AssignmentAnswerJpaRepository;
import com.edutest.persistance.repository.CodeSubmissionJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class AnswerQueryService {

    private final AttemptAssignmentLoader loader;
    private final AnswerDtoMapper answerDtoMapper;
    private final AssignmentAnswerJpaRepository answerRepository;
    private final CodeSubmissionJpaRepository codeSubmissionRepository;

    public Optional<AnswerDto> getAnswer(Long testId, Long attemptId, Long assignmentId, Long studentId) {
        loader.getAttemptForStudent(testId, attemptId, studentId);
        AssignmentEntity assignment = loader.getAssignmentForTest(testId, assignmentId);

        if (assignment.getType() == AssignmentType.CODING) {
            return codeSubmissionRepository.findByTestAttemptIdAndAssignmentId(attemptId, assignmentId)
                    .map(answerDtoMapper::toDto);
        } else {
            return answerRepository.findByTestAttemptIdAndAssignmentId(attemptId, assignmentId)
                    .map(answerDtoMapper::toDto);
        }
    }

    public List<AnswerDto> getAllAnswers(Long testId, Long attemptId, Long studentId) {
        loader.getAttemptForStudent(testId, attemptId, studentId);

        List<AnswerDto> answers = new ArrayList<>();

        List<AssignmentAnswerEntity> nonCodeAnswers = answerRepository.findByTestAttemptId(attemptId);
        answers.addAll(nonCodeAnswers.stream()
                .map(answerDtoMapper::toDto)
                .collect(Collectors.toList()));

        List<CodeSubmissionEntity> codeAnswers = codeSubmissionRepository.findByTestAttemptId(attemptId);
        answers.addAll(codeAnswers.stream()
                .map(answerDtoMapper::toDto)
                .collect(Collectors.toList()));

        return answers;
    }
}
