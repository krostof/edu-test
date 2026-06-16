package com.edutest.service.userservice;

import com.edutest.persistence.entity.test.TestEntity;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.repository.StudentGroupJpaRepository;
import com.edutest.persistence.repository.TestRepository;
import com.edutest.persistence.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserPermissionService {

    private final UserRepository userRepository;
    private final StudentGroupJpaRepository studentGroupJpaRepository;
    private final TestRepository testRepository;

    public boolean canUserCreateTests(Long userId) {
        return userRepository.findById(userId)
                .map(UserEntity::isTeacher)
                .orElse(false);
    }

    public boolean canUserAccessGroup(Long userId, Long groupId) {
        UserEntity user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return false;
        }

        if (user.isAdmin()) {
            return true;
        }

        if (user.isStudent()) {
            return user.getStudentGroup() != null && user.getStudentGroup().getId().equals(groupId);
        }

        if (user.isTeacher()) {
            return studentGroupJpaRepository.findByTeacher(user).stream()
                    .anyMatch(g -> g.getId().equals(groupId));
        }

        return false;
    }

    public boolean hasUserPermission(Long userId, String permission) {
        UserEntity user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return false;
        }

        return switch (permission) {
            case "CREATE_TEST" -> user.isTeacher();
            case "MANAGE_USERS" -> user.isAdmin();
            case "MANAGE_GROUPS" -> user.isAdmin();
            case "VIEW_ALL_RESULTS" -> user.isTeacher();
            case "TAKE_TESTS" -> user.isStudent();
            default -> false;
        };
    }

    public boolean canStudentTakeTest(Long studentId, Long testId) {
        log.debug("Checking if student {} can take test {}", studentId, testId);

        UserEntity student = userRepository.findById(studentId).orElse(null);
        if (student == null || !student.isStudent()) {
            return false;
        }

        TestEntity test = testRepository.findById(testId).orElse(null);
        if (test == null) {
            return false;
        }

        return test.isAvailableForStudent(student);
    }
}
