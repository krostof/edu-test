package com.edutest.webserver.service;

import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoginGeneratorTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private LoginGenerator loginGenerator;

    @Test
    void generatesInitialPlusLastNameLowercase() {
        when(userRepository.findByUsername("jkowalski")).thenReturn(Optional.empty());

        assertThat(loginGenerator.generateLogin("Jan", "Kowalski")).isEqualTo("jkowalski");
    }

    @Test
    void stripsPolishCharacters() {
        when(userRepository.findByUsername("lzolw")).thenReturn(Optional.empty());

        assertThat(loginGenerator.generateLogin("Łukasz", "Żółw")).isEqualTo("lzolw");
    }

    @Test
    void appendsSuffixStartingAtTwoOnCollision() {
        when(userRepository.findByUsername("jkowalski")).thenReturn(Optional.of(new UserEntity()));
        when(userRepository.findByUsername("jkowalski2")).thenReturn(Optional.empty());

        assertThat(loginGenerator.generateLogin("Jan", "Kowalski")).isEqualTo("jkowalski2");
    }
}
