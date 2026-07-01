package com.edutest.service.codeexecution;

import com.edutest.persistence.entity.code.CodeSubmissionEntity;
import com.edutest.persistence.repository.CodeSubmissionJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PreviewSubmissionLoader {

    private final CodeSubmissionJpaRepository submissionRepository;

    @Transactional(readOnly = true)
    public Optional<CodeSubmissionEntity> loadInitialized(Long submissionId) {
        return submissionRepository.findById(submissionId)
                .map(submission -> {
                    submission.getAssignment().getTestCases().size();
                    return submission;
                });
    }
}
