package com.edutest.service.assignmentservice;

import com.edutest.domain.assignment.Assignment;
import com.edutest.domain.assignment.AssignmentType;
import com.edutest.domain.assignment.ValidationResult;
import com.edutest.persistence.entity.assignment.AssignmentEntity;
import com.edutest.persistence.repository.AssignmentJpaRepository;
import com.edutest.util.AssignmentEntityMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    public List<Assignment> findByTestIdAndType(Long testId, AssignmentType type) {
        log.debug("Finding assignments by test id: {} and type: {}", testId, type);
        Class<? extends AssignmentEntity> entityClass = assignmentEntityMapper.entityClassFor(type);
        return assignmentJpaRepository.findByTestEntityIdOrderByOrderNumber(testId).stream()
                .filter(entity -> entity.getClass().equals(entityClass))
                .map(assignmentEntityMapper::toDomain)
                .toList();
    }

    public Page<Assignment> findByType(AssignmentType type, Pageable pageable) {
        log.debug("Finding assignments by type: {} with pagination", type);
        Class<? extends AssignmentEntity> entityClass = assignmentEntityMapper.entityClassFor(type);
        return assignmentJpaRepository.findByType(entityClass, pageable)
                .map(assignmentEntityMapper::toDomain);
    }

    public Page<Assignment> searchAssignments(String searchTerm, Pageable pageable) {
        log.debug("Searching assignments with term: {}", searchTerm);
        return assignmentJpaRepository.findByTitleOrDescriptionContaining(searchTerm, pageable)
                .map(assignmentEntityMapper::toDomain);
    }

    public ValidationResult validateAnswer(Long assignmentId, String answer) {
        log.debug("Validating answer for assignment: {}", assignmentId);
        Assignment assignment = findById(assignmentId);
        return assignment.validateAnswer(answer);
    }

    public Float calculateScore(Long assignmentId, String answer) {
        log.debug("Calculating score for assignment: {}", assignmentId);
        Assignment assignment = findById(assignmentId);
        return assignment.calculateScore(answer);
    }

    public long countByTestId(Long testId) {
        return assignmentJpaRepository.countByTestEntityId(testId);
    }

    public Float getTotalPointsByTestId(Long testId) {
        return assignmentJpaRepository.sumPointsByTestId(testId);
    }

    public long countByType(AssignmentType type) {
        return assignmentJpaRepository.countByType(assignmentEntityMapper.entityClassFor(type));
    }
}
