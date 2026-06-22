package com.edutest.service.testservice;

import com.edutest.domain.test.Test;
import com.edutest.domain.user.User;
import com.edutest.persistence.entity.test.TestEntity;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.repository.TestAttemptJpaRepository;
import com.edutest.persistence.repository.TestRepository;
import com.edutest.persistence.repository.UserRepository;
import com.edutest.util.TestMapper;
import com.edutest.util.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class TestCommandService {

    private final TestRepository testRepository;
    private final UserRepository userRepository;
    private final TestAttemptJpaRepository testAttemptJpaRepository;
    private final UserMapper userMapper;
    private final TestMapper testMapper;

    public Test createTest(String title, String description, LocalDateTime startDate,
                          LocalDateTime endDate, Integer timeLimit, Boolean allowNavigation,
                          Boolean randomizeOrder, Long createdById) {

        log.info("Creating test: title={}, createdById={}", title, createdById);

        UserEntity creatorEntity = userRepository.findById(createdById)
                .orElseThrow(() -> new IllegalArgumentException("Creator not found with id: " + createdById));

        User creator = userMapper.toUser(creatorEntity);
        if (!creator.isTeacher()) {
            throw new IllegalArgumentException("Only teachers can create tests");
        }

        validateTestDates(startDate, endDate);

        if (testRepository.existsByTitleAndCreatedBy(title, creatorEntity)) {
            throw new IllegalArgumentException("Test with title '" + title + "' already exists for this user");
        }

        TestEntity testEntity = TestEntity.builder()
                .title(title)
                .description(description)
                .startDate(startDate)
                .endDate(endDate)
                .timeLimit(timeLimit)
                .allowNavigation(allowNavigation != null ? allowNavigation : true)
                .randomizeOrder(randomizeOrder != null ? randomizeOrder : false)
                .createdBy(creatorEntity)
                .build();

        TestEntity savedEntity = testRepository.save(testEntity);
        log.info("Test created successfully with id={}", savedEntity.getId());

        return testMapper.toDomain(savedEntity);
    }

    public Test updateTest(Long id, String title, String description, LocalDateTime startDate,
                          LocalDateTime endDate, Integer timeLimit, Boolean allowNavigation,
                          Boolean randomizeOrder) {

        log.info("Updating test: id={}", id);

        TestEntity existingEntity = testRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Test not found with id: " + id));

        boolean hasInProgressAttempts = !testAttemptJpaRepository.findInProgressByTestId(id).isEmpty();

        if (hasInProgressAttempts) {
            if (startDate != null) {
                throw new IllegalStateException("Cannot change start date while students are taking the test");
            }
            if (endDate != null && endDate.isBefore(existingEntity.getEndDate())) {
                throw new IllegalStateException("Cannot reduce end date while students are taking the test");
            }
            if (timeLimit != null && existingEntity.getTimeLimit() == null) {
                throw new IllegalStateException("Cannot add a time limit while students are taking the test");
            }
            if (timeLimit != null && existingEntity.getTimeLimit() != null && timeLimit < existingEntity.getTimeLimit()) {
                throw new IllegalStateException("Cannot reduce time limit while students are taking the test");
            }
            if (allowNavigation != null) {
                throw new IllegalStateException("Cannot change navigation settings while students are taking the test");
            }
            if (randomizeOrder != null) {
                throw new IllegalStateException("Cannot change randomization settings while students are taking the test");
            }
        }

        if (title != null && !title.equals(existingEntity.getTitle())) {
            if (testRepository.existsByTitleAndCreatedBy(title, existingEntity.getCreatedBy())) {
                throw new IllegalArgumentException("Test with title '" + title + "' already exists for this user");
            }
            existingEntity.setTitle(title);
        }

        if (description != null) {
            existingEntity.setDescription(description);
        }

        if (startDate != null && endDate != null) {
            validateTestDates(startDate, endDate);
            existingEntity.setStartDate(startDate);
            existingEntity.setEndDate(endDate);
        } else if (startDate != null) {
            validateTestDates(startDate, existingEntity.getEndDate());
            existingEntity.setStartDate(startDate);
        } else if (endDate != null) {
            validateTestDates(existingEntity.getStartDate(), endDate);
            existingEntity.setEndDate(endDate);
        }

        if (timeLimit != null) {
            existingEntity.setTimeLimit(timeLimit);
        }

        if (allowNavigation != null) {
            existingEntity.setAllowNavigation(allowNavigation);
        }

        if (randomizeOrder != null) {
            existingEntity.setRandomizeOrder(randomizeOrder);
        }

        TestEntity updatedEntity = testRepository.save(existingEntity);
        log.info("Test updated successfully with id={}", updatedEntity.getId());

        return testMapper.toDomain(updatedEntity);
    }

    public void deleteTest(Long id) {
        log.info("Soft-deleting test with id: {}", id);

        TestEntity testEntity = testRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Test not found with id: " + id));

        testEntity.setDeletedAt(LocalDateTime.now());
        testRepository.save(testEntity);
        log.info("Test {} soft-deleted successfully", id);
    }

    @Transactional(readOnly = true)
    public List<Test> getDeletedTests() {
        return testRepository.findAllDeleted().stream()
                .map(testMapper::toDomain)
                .toList();
    }

    public Test restoreTest(Long id) {
        log.info("Restoring test with id: {}", id);

        if (testRepository.findDeletedById(id).isEmpty()) {
            throw new IllegalArgumentException("Deleted test not found with id: " + id);
        }

        testRepository.restoreById(id);

        return testRepository.findById(id)
                .map(testMapper::toDomain)
                .orElseThrow(() -> new IllegalStateException("Test not visible after restore: " + id));
    }

    private void validateTestDates(LocalDateTime startDate, LocalDateTime endDate) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Start date and end date cannot be null");
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date cannot be after end date");
        }

        if (endDate.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("End date cannot be in the past");
        }
    }
}
