package com.edutest.service.userservice;

import com.edutest.api.model.UserProfile;
import com.edutest.domain.user.User;
import com.edutest.domain.user.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private final UserPasswordService userPasswordService;
    private final UserPermissionService userPermissionService;
    private final UserQueryService userQueryService;
    private final UserAccountService userAccountService;

    public boolean validatePassword(String password) {
        return userPasswordService.validatePassword(password);
    }

    public void lockUserAccount(Long userId, String reason) {
        userAccountService.lockUserAccount(userId, reason);
    }

    public void unlockUserAccount(Long userId) {
        userAccountService.unlockUserAccount(userId);
    }

    @Transactional(readOnly = true)
    public boolean canUserCreateTests(Long userId) {
        return userPermissionService.canUserCreateTests(userId);
    }

    @Transactional(readOnly = true)
    public boolean canUserAccessGroup(Long userId, Long groupId) {
        return userPermissionService.canUserAccessGroup(userId, groupId);
    }

    @Transactional(readOnly = true)
    public boolean hasUserPermission(Long userId, String permission) {
        return userPermissionService.hasUserPermission(userId, permission);
    }

    public void changePassword(Long userId, String currentPassword, String newPassword) {
        userPasswordService.changePassword(userId, currentPassword, newPassword);
    }

    public UserProfile updateUserProfile(Long userId, String firstName, String lastName, String email) {
        return userAccountService.updateUserProfile(userId, firstName, lastName, email);
    }

    @Transactional(readOnly = true)
    public boolean canStudentTakeTest(Long studentId, Long testId) {
        return userPermissionService.canStudentTakeTest(studentId, testId);
    }

    @Transactional(readOnly = true)
    public List<User> findTeachersForGroup(Long groupId) {
        return userQueryService.findTeachersForGroup(groupId);
    }

    @Transactional(readOnly = true)
    public int getUserTestCount(Long userId) {
        return userQueryService.getUserTestCount(userId);
    }

    @Transactional(readOnly = true)
    public Page<User> searchUsers(String searchTerm, UserRole role, Boolean isActive, Pageable pageable) {
        return userQueryService.searchUsers(searchTerm, role, isActive, pageable);
    }

    @Transactional(readOnly = true)
    public List<User> findUsersByGroup(Long groupId) {
        return userQueryService.findUsersByGroup(groupId);
    }

    @Transactional(readOnly = true)
    public List<User> findActiveStudents() {
        return userQueryService.findActiveStudents();
    }

    @Transactional(readOnly = true)
    public List<User> findActiveTeachers() {
        return userQueryService.findActiveTeachers();
    }

    @Transactional(readOnly = true)
    public Page<User> findUsersByRole(UserRole role, Pageable pageable) {
        return userQueryService.findUsersByRole(role, pageable);
    }

    @Transactional(readOnly = true)
    public long countActiveUsers() {
        return userQueryService.countActiveUsers();
    }

    @Transactional(readOnly = true)
    public long countUsersByRole(UserRole role) {
        return userQueryService.countUsersByRole(role);
    }

    @Transactional(readOnly = true)
    public User findById(Long userId) {
        return userQueryService.findById(userId);
    }

    @Transactional(readOnly = true)
    public User findByUsername(String username) {
        return userQueryService.findByUsername(username);
    }

    @Transactional(readOnly = true)
    public User findByEmail(String email) {
        return userQueryService.findByEmail(email);
    }

    @Transactional(readOnly = true)
    public boolean existsByUsername(String username) {
        return userQueryService.existsByUsername(username);
    }

    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        return userQueryService.existsByEmail(email);
    }
}
