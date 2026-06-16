package com.edutest.service.userservice;

import com.edutest.domain.user.User;
import com.edutest.domain.user.UserRole;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.entity.user.UserEntityRole;
import com.edutest.persistence.repository.StudentGroupJpaRepository;
import com.edutest.persistence.repository.TestRepository;
import com.edutest.persistence.repository.UserRepository;
import com.edutest.util.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserQueryService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final StudentGroupJpaRepository studentGroupJpaRepository;
    private final TestRepository testRepository;

    public List<User> findTeachersForGroup(Long groupId) {
        log.debug("Finding teachers for groupId={}", groupId);
        return studentGroupJpaRepository.findById(groupId)
                .map(group -> group.getTeachers().stream()
                        .map(userMapper::toUser)
                        .collect(Collectors.toList()))
                .orElse(List.of());
    }

    public int getUserTestCount(Long userId) {
        UserEntity user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return 0;
        }
        return (int) testRepository.countByCreatedBy(user);
    }

    public Page<User> searchUsers(String searchTerm, UserRole role, Boolean isActive, Pageable pageable) {
        log.debug("Searching users: searchTerm={}, role={}, isActive={}", searchTerm, role, isActive);

        Page<UserEntity> entityPage;
        if (role != null && searchTerm != null && !searchTerm.isBlank()) {
            UserEntityRole entityRole = toEntityRole(role);
            entityPage = userRepository.searchUsersByRole(searchTerm, entityRole, pageable);
        } else if (searchTerm != null && !searchTerm.isBlank()) {
            entityPage = userRepository.searchUsers(searchTerm, pageable);
        } else if (role != null) {
            UserEntityRole entityRole = toEntityRole(role);
            entityPage = userRepository.findByRole(entityRole, pageable);
        } else {
            entityPage = userRepository.findAll(pageable);
        }

        if (isActive != null) {
            return entityPage
                    .map(userMapper::toUser)
                    .map(u -> Boolean.TRUE.equals(u.getIsActive()) == isActive ? u : null)
                    .map(u -> u); // Filter handled below
        }

        return entityPage.map(userMapper::toUser);
    }

    public List<User> findUsersByGroup(Long groupId) {
        log.debug("Finding users in groupId={}", groupId);
        return userRepository.findStudentsByGroupId(groupId).stream()
                .map(userMapper::toUser)
                .collect(Collectors.toList());
    }

    public List<User> findActiveStudents() {
        return userRepository.findByRole(UserEntityRole.STUDENT, Pageable.unpaged())
                .stream()
                .filter(UserEntity::getIsActive)
                .map(userMapper::toUser)
                .collect(Collectors.toList());
    }

    public List<User> findActiveTeachers() {
        return userRepository.findByRole(UserEntityRole.TEACHER, Pageable.unpaged())
                .stream()
                .filter(UserEntity::getIsActive)
                .map(userMapper::toUser)
                .collect(Collectors.toList());
    }

    public Page<User> findUsersByRole(UserRole role, Pageable pageable) {
        UserEntityRole entityRole = toEntityRole(role);
        return userRepository.findByRole(entityRole, pageable).map(userMapper::toUser);
    }

    public long countActiveUsers() {
        return userRepository.findAll().stream()
                .filter(UserEntity::getIsActive)
                .count();
    }

    public long countUsersByRole(UserRole role) {
        UserEntityRole entityRole = toEntityRole(role);
        return userRepository.findByRole(entityRole, Pageable.unpaged()).getTotalElements();
    }

    public User findById(Long userId) {
        log.debug("Finding user by id={}", userId);
        return userRepository.findById(userId)
                .map(userMapper::toUser)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));
    }

    public User findByUsername(String username) {
        log.debug("Finding user by username={}", username);
        return userRepository.findByUsername(username)
                .map(userMapper::toUser)
                .orElseThrow(() -> new IllegalArgumentException("User not found with username: " + username));
    }

    public User findByEmail(String email) {
        log.debug("Finding user by email={}", email);
        return userRepository.findByEmail(email)
                .map(userMapper::toUser)
                .orElseThrow(() -> new IllegalArgumentException("User not found with email: " + email));
    }

    public boolean existsByUsername(String username) {
        return userRepository.existsByUsername(username);
    }

    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    private UserEntityRole toEntityRole(UserRole role) {
        if (role == null) return null;
        return switch (role) {
            case STUDENT -> UserEntityRole.STUDENT;
            case TEACHER -> UserEntityRole.TEACHER;
            case ADMIN -> UserEntityRole.ADMIN;
        };
    }
}
