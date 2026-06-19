package com.edutest.service.testservice;

import com.edutest.domain.group.StudentGroup;
import com.edutest.domain.test.Test;
import com.edutest.domain.test.TestAttempt;
import com.edutest.dto.StudentTestDto;
import com.edutest.persistence.entity.test.TestEntity;
import com.edutest.persistence.entity.user.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class TestService {

    private final TestCommandService testCommandService;
    private final TestQueryService testQueryService;
    private final TestAvailabilityService testAvailabilityService;
    private final TestGroupAssignmentService testGroupAssignmentService;

    public Test createTest(String title, String description, LocalDateTime startDate,
                          LocalDateTime endDate, Integer timeLimit, Boolean allowNavigation,
                          Boolean randomizeOrder, Long createdById) {
        return testCommandService.createTest(title, description, startDate, endDate,
                timeLimit, allowNavigation, randomizeOrder, createdById);
    }

    @Transactional(readOnly = true)
    public Test findById(Long id) {
        return testQueryService.findById(id);
    }

    @Transactional(readOnly = true)
    public List<Test> findByCreatedBy(Long createdById) {
        return testQueryService.findByCreatedBy(createdById);
    }

    @Transactional(readOnly = true)
    public Page<Test> findByCreatedBy(Long createdById, Pageable pageable) {
        return testQueryService.findByCreatedBy(createdById, pageable);
    }

    @Transactional(readOnly = true)
    public Page<TestEntity> findAll(Pageable pageable) {
        return testQueryService.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public List<Test> findActiveTests() {
        return testQueryService.findActiveTests();
    }

    @Transactional(readOnly = true)
    public List<Test> findUpcomingTests() {
        return testQueryService.findUpcomingTests();
    }

    @Transactional(readOnly = true)
    public List<Test> findExpiredTests() {
        return testQueryService.findExpiredTests();
    }

    @Transactional(readOnly = true)
    public List<Test> findAvailableTestsForStudent(Long studentId) {
        return testAvailabilityService.findAvailableTestsForStudent(studentId);
    }

    @Transactional(readOnly = true)
    public List<StudentTestDto> findAllTestsForStudentWithStatus(Long studentId, String timeStatusFilter) {
        return testAvailabilityService.findAllTestsForStudentWithStatus(studentId, timeStatusFilter);
    }

    @Transactional(readOnly = true)
    public List<Test> findTestsByGroup(Long groupId) {
        return testQueryService.findTestsByGroup(groupId);
    }

    @Transactional(readOnly = true)
    public List<Test> findTestsForUser(UserEntity currentUser, Long groupId) {
        if (groupId != null) {
            return testQueryService.findTestsByGroup(groupId);
        }
        if (currentUser.isStudent()) {
            return testAvailabilityService.findAvailableTestsForStudent(currentUser.getId());
        }
        if (currentUser.isTeacher()) {
            return testQueryService.findByCreatedBy(currentUser.getId());
        }
        return List.of();
    }

    @Transactional(readOnly = true)
    public Page<Test> searchTests(String searchTerm, Pageable pageable) {
        return testQueryService.searchTests(searchTerm, pageable);
    }

    public Test updateTest(Long id, String title, String description, LocalDateTime startDate,
                          LocalDateTime endDate, Integer timeLimit, Boolean allowNavigation,
                          Boolean randomizeOrder) {
        return testCommandService.updateTest(id, title, description, startDate, endDate,
                timeLimit, allowNavigation, randomizeOrder);
    }

    public void deleteTest(Long id) {
        testCommandService.deleteTest(id);
    }

    @Transactional(readOnly = true)
    public List<Test> getDeletedTests() {
        return testCommandService.getDeletedTests();
    }

    public Test restoreTest(Long id) {
        return testCommandService.restoreTest(id);
    }

    public Test assignGroupToTest(Long testId, Long groupId) {
        return testGroupAssignmentService.assignGroupToTest(testId, groupId);
    }

    public Test removeGroupFromTest(Long testId, Long groupId) {
        return testGroupAssignmentService.removeGroupFromTest(testId, groupId);
    }

    @Transactional(readOnly = true)
    public List<StudentGroup> getTestGroups(Long testId) {
        return testGroupAssignmentService.getTestGroups(testId);
    }

    @Transactional(readOnly = true)
    public boolean isTestAvailableForStudent(Long testId, Long studentId) {
        return testAvailabilityService.isTestAvailableForStudent(testId, studentId);
    }

    @Transactional(readOnly = true)
    public boolean hasStudentStartedAttempt(Long testId, Long studentId) {
        return testAvailabilityService.hasStudentStartedAttempt(testId, studentId);
    }

    @Transactional(readOnly = true)
    public TestAttempt getStudentAttempt(Long testId, Long studentId) {
        return testAvailabilityService.getStudentAttempt(testId, studentId);
    }

    @Transactional(readOnly = true)
    public int getTestTotalPoints(Long testId) {
        return testQueryService.getTestTotalPoints(testId);
    }

    @Transactional(readOnly = true)
    public int getTestAssignmentCount(Long testId) {
        return testQueryService.getTestAssignmentCount(testId);
    }

    @Transactional(readOnly = true)
    public long countTests() {
        return testQueryService.countTests();
    }

    @Transactional(readOnly = true)
    public long countTestsByCreator(Long createdById) {
        return testQueryService.countTestsByCreator(createdById);
    }
}
