package com.edutest.service.userservice;

import com.edutest.api.model.CreateStudentRequest;
import com.edutest.api.model.CreateTeacherRequest;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.repository.UserRepository;
import com.edutest.service.auth.AccountActivationService;
import com.edutest.service.port.LoginGeneratorPort;
import com.edutest.util.UserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserProvisioningServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private UserMapper userMapper;
    @Mock private LoginGeneratorPort loginGenerator;
    @Mock private AccountActivationService activationService;

    @InjectMocks private UserProvisioningService service;

    @Test
    void createStudentGeneratesLoginNumberInactiveAndSendsActivation() {
        CreateStudentRequest req = new CreateStudentRequest()
                .email("jan@example.com").firstName("Jan").lastName("Kowalski");
        UserEntity entity = new UserEntity();
        when(userRepository.existsByEmail("jan@example.com")).thenReturn(false);
        when(userMapper.toStudentEntity(req)).thenReturn(entity);
        when(loginGenerator.generateLogin("Jan", "Kowalski")).thenReturn("jkowalski");
        when(userRepository.nextStudentNumber()).thenReturn(100000L);
        when(userRepository.save(entity)).thenReturn(entity);

        service.createStudent(req);

        assertThat(entity.getUsername()).isEqualTo("jkowalski");
        assertThat(entity.getStudentNumber()).isEqualTo("100000");
        verify(activationService).issueActivation(entity);
    }

    @Test
    void createTeacherGeneratesLoginInactiveAndSendsActivation() {
        CreateTeacherRequest req = new CreateTeacherRequest()
                .email("ewa@example.com").firstName("Ewa").lastName("Nowak").employeeId("E1");
        UserEntity entity = new UserEntity();
        when(userRepository.existsByEmail("ewa@example.com")).thenReturn(false);
        when(userMapper.toTeacherEntity(req)).thenReturn(entity);
        when(loginGenerator.generateLogin("Ewa", "Nowak")).thenReturn("enowak");
        when(userRepository.save(entity)).thenReturn(entity);

        service.createTeacher(req);

        assertThat(entity.getUsername()).isEqualTo("enowak");
        verify(activationService).issueActivation(entity);
        verify(userRepository, never()).nextStudentNumber();
    }
}
