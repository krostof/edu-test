package com.edutest.service.userservice;

import com.edutest.api.model.*;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.repository.UserRepository;
import com.edutest.service.auth.AccountActivationService;
import com.edutest.service.port.LoginGeneratorPort;
import com.edutest.util.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserProvisioningService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final LoginGeneratorPort loginGenerator;
    private final AccountActivationService activationService;

    @Transactional
    public UserProfile createStudent(CreateStudentRequest request) {
        validateUserDoesNotExist(request.getEmail());

        UserEntity userEntity = userMapper.toStudentEntity(request);
        userEntity.setUsername(loginGenerator.generateLogin(request.getFirstName(), request.getLastName()));
        userEntity.setStudentNumber(String.valueOf(userRepository.nextStudentNumber()));

        UserEntity savedUser = userRepository.save(userEntity);
        activationService.issueActivation(savedUser);
        return userMapper.toUserProfile(savedUser);
    }

    @Transactional
    public UserProfile createTeacher(CreateTeacherRequest request) {
        validateUserDoesNotExist(request.getEmail());

        UserEntity userEntity = userMapper.toTeacherEntity(request);
        userEntity.setUsername(loginGenerator.generateLogin(request.getFirstName(), request.getLastName()));

        UserEntity savedUser = userRepository.save(userEntity);
        activationService.issueActivation(savedUser);
        return userMapper.toUserProfile(savedUser);
    }

    private void validateUserDoesNotExist(String email) {
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already exists: " + email);
        }
    }
}
