package com.edutest.service.userservice;

import com.edutest.api.model.*;
import com.edutest.persistance.entity.user.UserEntity;
import com.edutest.persistance.repository.UserRepository;
import com.edutest.service.port.LoginGeneratorPort;
import com.edutest.util.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserProvisioningService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final LoginGeneratorPort loginGenerator;

    @Transactional
    public UserProfile createStudent(CreateStudentRequest request) {
        validateUserDoesNotExist(request.getEmail());

        String encodedPassword = passwordEncoder.encode(request.getPassword());
        UserEntity userEntity = userMapper.toStudentEntity(request, encodedPassword);

        userEntity.setUsername(loginGenerator.generateLogin(request.getFirstName(), request.getLastName()));

        UserEntity savedUser = userRepository.save(userEntity);
        return userMapper.toUserProfile(savedUser);
    }

    @Transactional
    public UserProfile createTeacher(CreateTeacherRequest request) {
        validateUserDoesNotExist(request.getEmail());

        String encodedPassword = passwordEncoder.encode(request.getPassword());
        UserEntity userEntity = userMapper.toTeacherEntity(request, encodedPassword);

        UserEntity savedUser = userRepository.save(userEntity);
        return userMapper.toUserProfile(savedUser);
    }

    private void validateUserDoesNotExist(String email) {
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already exists: " + email);
        }
    }
}
