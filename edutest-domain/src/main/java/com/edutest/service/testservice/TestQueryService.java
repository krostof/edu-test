package com.edutest.service.testservice;

import com.edutest.domain.test.Test;
import com.edutest.persistence.entity.test.TestEntity;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.repository.StudentGroupJpaRepository;
import com.edutest.persistence.repository.TestRepository;
import com.edutest.persistence.repository.UserRepository;
import com.edutest.util.TestMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TestQueryService {

    private final TestRepository testRepository;
    private final UserRepository userRepository;
    private final StudentGroupJpaRepository studentGroupJpaRepository;
    private final TestMapper testMapper;

    public Test findById(Long id) {
        log.debug("Finding test by id: {}", id);
        return testRepository.findById(id)
                .map(testMapper::toDomain)
                .orElseThrow(() -> new IllegalArgumentException("Test not found with id: " + id));
    }

    public List<Test> findByCreatedBy(Long createdById) {
        log.debug("Finding tests by creator id: {}", createdById);
        UserEntity creatorEntity = userRepository.findById(createdById)
                .orElseThrow(() -> new IllegalArgumentException("Creator not found with id: " + createdById));

        return testRepository.findByCreatedBy(creatorEntity).stream()
                .map(testMapper::toDomain)
                .collect(Collectors.toList());
    }

    public Page<Test> findByCreatedBy(Long createdById, Pageable pageable) {
        log.debug("Finding tests by creator id: {} with pagination", createdById);
        UserEntity creatorEntity = userRepository.findById(createdById)
                .orElseThrow(() -> new IllegalArgumentException("Creator not found with id: " + createdById));

        return testRepository.findByCreatedBy(creatorEntity, pageable)
                .map(testMapper::toDomain);
    }

    public Page<TestEntity> findAll(Pageable pageable) {
        log.debug("Finding all tests with pagination");
        return testRepository.findAll(pageable);
    }

    public List<Test> findActiveTests() {
        log.debug("Finding active tests");
        return testRepository.findActiveTests().stream()
                .map(testMapper::toDomain)
                .collect(Collectors.toList());
    }

    public List<Test> findUpcomingTests() {
        log.debug("Finding upcoming tests");
        return testRepository.findUpcomingTests().stream()
                .map(testMapper::toDomain)
                .collect(Collectors.toList());
    }

    public List<Test> findExpiredTests() {
        log.debug("Finding expired tests");
        return testRepository.findExpiredTests().stream()
                .map(testMapper::toDomain)
                .collect(Collectors.toList());
    }

    public List<Test> findTestsByGroup(Long groupId) {
        log.debug("Finding tests by group: {}", groupId);
        if (!studentGroupJpaRepository.existsById(groupId)) {
            throw new IllegalArgumentException("Group not found with id: " + groupId);
        }

        return testRepository.findTestsByGroupId(groupId).stream()
                .map(testMapper::toDomain)
                .collect(Collectors.toList());
    }

    public Page<Test> searchTests(String searchTerm, Pageable pageable) {
        log.debug("Searching tests with term: {}", searchTerm);
        return testRepository.findByTitleOrDescriptionContaining(searchTerm, pageable)
                .map(testMapper::toDomain);
    }

    public int getTestTotalPoints(Long testId) {
        log.debug("Getting total points for test: {}", testId);
        Test test = findById(testId);
        return test.getTotalPoints();
    }

    public int getTestAssignmentCount(Long testId) {
        log.debug("Getting assignment count for test: {}", testId);
        Test test = findById(testId);
        return test.getAssignmentCount();
    }

    public long countTests() {
        return testRepository.count();
    }

    public long countTestsByCreator(Long createdById) {
        UserEntity creatorEntity = userRepository.findById(createdById)
                .orElseThrow(() -> new IllegalArgumentException("Creator not found with id: " + createdById));

        return testRepository.countByCreatedBy(creatorEntity);
    }
}
