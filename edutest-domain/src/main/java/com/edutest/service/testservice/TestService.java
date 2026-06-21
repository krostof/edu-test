package com.edutest.service.testservice;

import com.edutest.domain.group.StudentGroup;
import com.edutest.domain.test.Test;
import com.edutest.dto.StudentTestDto;
import com.edutest.persistence.entity.user.UserEntity;
import lombok.RequiredArgsConstructor;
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
    public List<StudentTestDto> findAllTestsForStudentWithStatus(Long studentId, String timeStatusFilter) {
        return testAvailabilityService.findAllTestsForStudentWithStatus(studentId, timeStatusFilter);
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
}
