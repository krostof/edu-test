package com.edutest.service.testservice;

import com.edutest.domain.group.StudentGroup;
import com.edutest.domain.test.Test;
import com.edutest.domain.user.User;
import com.edutest.event.TestAssignedToGroupEvent;
import com.edutest.persistance.entity.group.StudentGroupEntity;
import com.edutest.persistance.entity.test.TestEntity;
import com.edutest.persistance.entity.user.UserEntity;
import com.edutest.persistance.repository.StudentGroupJpaRepository;
import com.edutest.persistance.repository.TestRepository;
import com.edutest.util.TestMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class TestGroupAssignmentService {

    private final TestRepository testRepository;
    private final StudentGroupJpaRepository studentGroupJpaRepository;
    private final TestMapper testMapper;
    private final ApplicationEventPublisher eventPublisher;

    public Test assignGroupToTest(Long testId, Long groupId) {
        log.info("Assigning group {} to test {}", groupId, testId);

        TestEntity testEntity = testRepository.findById(testId)
                .orElseThrow(() -> new IllegalArgumentException("Test not found with id: " + testId));
        StudentGroupEntity groupEntity = studentGroupJpaRepository.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException("Group not found with id: " + groupId));

        if (testEntity.getAssignedGroups().contains(groupEntity)) {
            throw new IllegalArgumentException("Group is already assigned to this test");
        }

        testEntity.addGroup(groupEntity);
        TestEntity updatedEntity = testRepository.save(testEntity);

        log.info("Group {} assigned to test {} successfully", groupId, testId);

        // Notify students after the assignment is committed.
        // EmailNotificationListener picks this up @Async + @TransactionalEventListener.
        eventPublisher.publishEvent(new TestAssignedToGroupEvent(testId, groupId));

        return testMapper.toDomain(updatedEntity);
    }

    public Test removeGroupFromTest(Long testId, Long groupId) {
        log.info("Removing group {} from test {}", groupId, testId);

        TestEntity testEntity = testRepository.findById(testId)
                .orElseThrow(() -> new IllegalArgumentException("Test not found with id: " + testId));
        StudentGroupEntity groupEntity = studentGroupJpaRepository.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException("Group not found with id: " + groupId));

        if (!testEntity.getAssignedGroups().contains(groupEntity)) {
            throw new IllegalArgumentException("Group is not assigned to this test");
        }

        testEntity.removeGroup(groupEntity);
        TestEntity updatedEntity = testRepository.save(testEntity);

        log.info("Group {} removed from test {} successfully", groupId, testId);
        return testMapper.toDomain(updatedEntity);
    }

    @Transactional(readOnly = true)
    public List<StudentGroup> getTestGroups(Long testId) {
        log.debug("Getting groups for test: {}", testId);
        TestEntity testEntity = testRepository.findById(testId)
                .orElseThrow(() -> new IllegalArgumentException("Test not found with id: " + testId));

        return testEntity.getAssignedGroups().stream()
                .map(this::toStudentGroup)
                .collect(Collectors.toList());
    }

    private StudentGroup toStudentGroup(StudentGroupEntity entity) {
        // Force load students to get correct count (they are LAZY loaded)
        List<User> students = new ArrayList<>();
        if (entity.getStudents() != null) {
            for (UserEntity studentEntity : entity.getStudents()) {
                User student = User.builder()
                        .username(studentEntity.getUsername())
                        .email(studentEntity.getEmail())
                        .firstName(studentEntity.getFirstName())
                        .lastName(studentEntity.getLastName())
                        .build();
                student.setId(studentEntity.getId());
                students.add(student);
            }
        }

        StudentGroup group = StudentGroup.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .students(students)
                .build();

        return group;
    }
}
