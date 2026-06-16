package com.edutest.service.testservice;

import com.edutest.domain.test.Test;
import com.edutest.domain.test.TestAttempt;
import com.edutest.domain.user.User;
import com.edutest.dto.StudentTestDto;
import com.edutest.persistence.entity.test.TestAttemptEntity;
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
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TestAvailabilityService {

    private final TestRepository testRepository;
    private final TestAttemptJpaRepository testAttemptJpaRepository;
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final TestMapper testMapper;
    private final TestQueryService testQueryService;
    private final StudentTestDtoMapper studentTestDtoMapper;

    public List<Test> findAvailableTestsForStudent(Long studentId) {
        log.debug("Finding available tests for student: {}", studentId);
        UserEntity studentEntity = userRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found with id: " + studentId));

        User student = userMapper.toUser(studentEntity);
        if (!student.isStudent()) {
            throw new IllegalArgumentException("User with id " + studentId + " is not a student");
        }

        return testRepository.findAvailableTestsForStudent(studentId).stream()
                .map(testMapper::toDomain)
                .collect(Collectors.toList());
    }

    public List<StudentTestDto> findAllTestsForStudentWithStatus(Long studentId, String timeStatusFilter) {
        log.debug("Finding all tests for student: {} with filter: {}", studentId, timeStatusFilter);
        UserEntity studentEntity = userRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found with id: " + studentId));

        User student = userMapper.toUser(studentEntity);
        if (!student.isStudent()) {
            throw new IllegalArgumentException("User with id " + studentId + " is not a student");
        }
        // dalczego uzywamy tu TestEntity?
        List<TestEntity> tests = testRepository.findAllTestsForStudent(studentId);
        List<TestAttemptEntity> attempts = testAttemptJpaRepository.findByStudentId(studentId);

        // Create a map of testId -> attempt for quick lookup
        Map<Long, TestAttemptEntity> attemptMap = attempts.stream()
                .collect(Collectors.toMap(
                        a -> a.getTestEntity().getId(),
                        a -> a,
                        (a1, a2) -> a1  // In case of duplicates, keep first
                ));

        LocalDateTime now = LocalDateTime.now();

        return tests.stream()
                .map(testEntity -> studentTestDtoMapper.toStudentTestDto(
                        testEntity, attemptMap.get(testEntity.getId()), now))
                .filter(dto -> {
                    // Apply time status filter if provided
                    if (timeStatusFilter == null || timeStatusFilter.isEmpty() || "ALL".equalsIgnoreCase(timeStatusFilter)) {
                        return true;
                    }
                    return timeStatusFilter.equalsIgnoreCase(dto.getTimeStatus());
                })
                .collect(Collectors.toList());
    }

    public boolean isTestAvailableForStudent(Long testId, Long studentId) {
        log.debug("Checking if test {} is available for student {}", testId, studentId);

        Test test = testQueryService.findById(testId);
        User student = userRepository.findById(studentId)
                .map(userMapper::toUser)
                .orElseThrow(() -> new IllegalArgumentException("Student not found with id: " + studentId));

        return test.isAvailableForStudent(student);
    }

    public boolean hasStudentStartedAttempt(Long testId, Long studentId) {
        log.debug("Checking if student {} has started attempt for test {}", studentId, testId);

        Test test = testQueryService.findById(testId);
        User student = userRepository.findById(studentId)
                .map(userMapper::toUser)
                .orElseThrow(() -> new IllegalArgumentException("Student not found with id: " + studentId));

        return test.hasStudentStartedAttempt(student);
    }

    public TestAttempt getStudentAttempt(Long testId, Long studentId) {
        log.debug("Getting attempt for student {} and test {}", studentId, testId);

        Test test = testQueryService.findById(testId);
        User student = userRepository.findById(studentId)
                .map(userMapper::toUser)
                .orElseThrow(() -> new IllegalArgumentException("Student not found with id: " + studentId));

        return test.getStudentAttempt(student);
    }
}
