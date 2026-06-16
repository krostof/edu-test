package com.edutest.service.userservice;

import com.edutest.api.model.*;
import com.edutest.dto.BatchOperationResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserManagementService {

    private final UserProvisioningService provisioningService;
    private final UserAdministrationService administrationService;

    @Transactional
    public UserProfile createStudent(CreateStudentRequest request) {
        return provisioningService.createStudent(request);
    }

    @Transactional
    public UserProfile createTeacher(CreateTeacherRequest request) {
        return provisioningService.createTeacher(request);
    }

    public UserPageResponse getAllUsers(UserRole role, int page, int size, String search) {
        return administrationService.getAllUsers(role, page, size, search);
    }

    public UserProfile getUserById(Long userId) {
        return administrationService.getUserById(userId);
    }

    @Transactional
    public UserProfile updateUser(Long userId, UpdateUserRequest request) {
        return administrationService.updateUser(userId, request);
    }

    @Transactional
    public UserProfile activateUser(Long userId) {
        return administrationService.activateUser(userId);
    }

    @Transactional
    public UserProfile deactivateUser(Long userId) {
        return administrationService.deactivateUser(userId);
    }

    @Transactional
    public void deleteUserWithValidation(Long userId) {
        administrationService.deleteUserWithValidation(userId);
    }

    @Transactional(readOnly = true)
    public List<UserProfile> getDeletedUsers() {
        return administrationService.getDeletedUsers();
    }

    @Transactional
    public UserProfile restoreUser(Long userId) {
        return administrationService.restoreUser(userId);
    }

    @Transactional
    public BatchOperationResult batchDeactivateUsers(List<Long> userIds) {
        return administrationService.batchDeactivateUsers(userIds);
    }

    @Transactional
    public BatchOperationResult batchDeleteUsers(List<Long> userIds) {
        return administrationService.batchDeleteUsers(userIds);
    }
}
