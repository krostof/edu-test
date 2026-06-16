package com.edutest.service.groupservice;

import com.edutest.domain.group.StudentGroup;
import com.edutest.persistance.entity.user.UserEntity;
import com.edutest.persistance.repository.StudentGroupJpaRepository;
import com.edutest.domain.user.User;
import com.edutest.persistance.repository.UserRepository;
import com.edutest.util.StudentGroupMapper;
import com.edutest.util.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudentGroupQueryService {

    private final StudentGroupJpaRepository studentGroupJpaRepository;
    private final StudentGroupMapper studentGroupMapper;
    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public StudentGroup findById(Long id) {
        log.debug("Finding student group by id: {}", id);
        return studentGroupJpaRepository.findById(id)
                .map(studentGroupMapper::toDomain)
                .orElseThrow(() -> new IllegalArgumentException("Student group not found with id: " + id));
    }

    public List<StudentGroup> findByTeacher(Long teacherId) {
        log.debug("Finding student groups by teacher id: {}", teacherId);
        UserEntity teacher = userRepository.findById(teacherId)
                .orElseThrow(() -> new IllegalArgumentException("Teacher not found with id: " + teacherId));

        return studentGroupJpaRepository.findByTeacher(teacher).stream()
                .map(studentGroupMapper::toDomain)
                .toList();
    }

    public Optional<StudentGroup> findByStudent(Long studentId) {
        log.debug("Finding student group by student id: {}", studentId);
        UserEntity student = userRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found with id: " + studentId));

        return studentGroupJpaRepository.findByStudent(student)
                .map(studentGroupMapper::toDomain);
    }

    public Page<StudentGroup> findAll(Pageable pageable) {
        log.debug("Finding all student groups with pagination");
        return studentGroupJpaRepository.findAll(pageable)
                .map(studentGroupMapper::toDomain);
    }

    public List<StudentGroup> findGroupsForUser(UserEntity currentUser) {
        if (currentUser.isStudent()) {
            return findByStudent(currentUser.getId()).map(List::of).orElse(List.of());
        }
        if (currentUser.isAdmin()) {
            return findAll(Pageable.unpaged()).getContent();
        }
        if (currentUser.isTeacher()) {
            return findByTeacher(currentUser.getId());
        }
        return List.of();
    }

    public Page<StudentGroup> findByTeacher(Long teacherId, Pageable pageable) {
        log.debug("Finding student groups by teacher id: {} with pagination", teacherId);
        UserEntity teacher = userRepository.findById(teacherId)
                .orElseThrow(() -> new IllegalArgumentException("Teacher not found with id: " + teacherId));

        return studentGroupJpaRepository.findByTeacher(teacher, pageable)
                .map(studentGroupMapper::toDomain);
    }

    public Page<StudentGroup> searchGroups(String searchTerm, Pageable pageable) {
        log.debug("Searching student groups with term: {}", searchTerm);
        return studentGroupJpaRepository.findByNameOrDescriptionContaining(searchTerm, pageable)
                .map(studentGroupMapper::toDomain);
    }

    public List<User> getGroupStudents(Long groupId) {
        log.debug("Getting students for group: {}", groupId);
        StudentGroup group = findById(groupId);
        return group.getStudents();
    }

    public List<User> getGroupTeachers(Long groupId) {
        log.debug("Getting teachers for group: {}", groupId);
        StudentGroup group = findById(groupId);
        return group.getTeachers();
    }

    public int getGroupStudentCount(Long groupId) {
        log.debug("Getting student count for group: {}", groupId);
        StudentGroup group = findById(groupId);
        return group.getStudentCount();
    }

    public boolean isStudentInGroup(Long groupId, Long studentId) {
        log.debug("Checking if student {} is in group {}", studentId, groupId);

        StudentGroup group = findById(groupId);
        User student = userRepository.findById(studentId)
                .map(userMapper::toUser)
                .orElseThrow(() -> new IllegalArgumentException("Student not found with id: " + studentId));

        return group.containsStudent(student);
    }
}
