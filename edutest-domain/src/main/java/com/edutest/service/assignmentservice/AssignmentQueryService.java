package com.edutest.service.assignmentservice;

import com.edutest.domain.assignment.Assignment;
import com.edutest.persistence.repository.AssignmentJpaRepository;
import com.edutest.util.AssignmentEntityMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssignmentQueryService {

    private final AssignmentJpaRepository assignmentJpaRepository;
    private final AssignmentEntityMapper assignmentEntityMapper;

    public Assignment findById(Long id) {
        log.debug("Finding assignment by id: {}", id);
        return assignmentJpaRepository.findById(id)
                .map(assignmentEntityMapper::toDomain)
                .orElseThrow(() -> new IllegalArgumentException("Assignment not found with id: " + id));
    }

    public List<Assignment> findByTestId(Long testId) {
        log.debug("Finding assignments by test id: {}", testId);
        return assignmentJpaRepository.findByTestEntityIdOrderByOrderNumber(testId).stream()
                .map(assignmentEntityMapper::toDomain)
                .toList();
    }
}
