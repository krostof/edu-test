package com.edutest.service.groupservice;

import com.edutest.domain.group.StudentGroup;
import com.edutest.persistance.entity.user.UserEntity;
import com.edutest.persistance.repository.StudentGroupJpaRepository;
import com.edutest.domain.user.User;
import com.edutest.persistance.repository.UserRepository;
import com.edutest.util.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class StudentGroupMembershipService {

    private final StudentGroupJpaRepository studentGroupJpaRepository;
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final StudentGroupQueryService queryService;
    private final StudentGroupCommandService commandService;

    public StudentGroup addTeacherToGroup(Long groupId, Long teacherId) {
        log.info("Adding teacher {} to group {}", teacherId, groupId);

        StudentGroup group = queryService.findById(groupId);
        User teacher = userRepository.findById(teacherId)
                .map(userMapper::toUser)
                .orElseThrow(() -> new IllegalArgumentException("Teacher not found with id: " + teacherId));

        if (!teacher.isTeacher()) {
            throw new IllegalArgumentException("User with id " + teacherId + " is not a teacher");
        }

        if (group.hasTeacher(teacher)) {
            throw new IllegalArgumentException("Teacher is already assigned to this group");
        }

        group.addTeacher(teacher);
        StudentGroup updatedGroup = commandService.persistStudentGroup(group);

        log.info("Teacher {} added to group {} successfully", teacherId, groupId);
        return updatedGroup;
    }

    public StudentGroup removeTeacherFromGroup(Long groupId, Long teacherId) {
        log.info("Removing teacher {} from group {}", teacherId, groupId);

        StudentGroup group = queryService.findById(groupId);
        User teacher = userRepository.findById(teacherId)
                .map(userMapper::toUser)
                .orElseThrow(() -> new IllegalArgumentException("Teacher not found with id: " + teacherId));

        if (!group.hasTeacher(teacher)) {
            throw new IllegalArgumentException("Teacher is not assigned to this group");
        }

        group.removeTeacher(teacher);
        StudentGroup updatedGroup = commandService.persistStudentGroup(group);

        log.info("Teacher {} removed from group {} successfully", teacherId, groupId);
        return updatedGroup;
    }

    public StudentGroup addStudentToGroup(Long groupId, Long studentId) {
        log.info("Adding student {} to group {}", studentId, groupId);

        StudentGroup group = queryService.findById(groupId);
        UserEntity studentEntity = userRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found with id: " + studentId));

        if (!studentEntity.isStudent()) {
            throw new IllegalArgumentException("User with id " + studentId + " is not a student");
        }

        if (studentEntity.getStudentGroup() != null) {
            if (studentEntity.getStudentGroup().getId().equals(groupId)) {
                throw new IllegalArgumentException("Student is already in this group");
            }
            throw new IllegalStateException("Student is already in group: " +
                studentEntity.getStudentGroup().getName());
        }

        // Update the owning side of the relationship (UserEntity.studentGroup)
        studentEntity.setStudentGroup(
            studentGroupJpaRepository.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException("Group not found with id: " + groupId))
        );
        userRepository.save(studentEntity);

        log.info("Student {} added to group {} successfully", studentId, groupId);
        return queryService.findById(groupId); // Reload to get updated students list
    }

    public StudentGroup addStudentsToGroup(Long groupId, List<Long> studentIds) {
        log.info("Adding {} students to group {}", studentIds.size(), groupId);

        var groupEntity = studentGroupJpaRepository.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException("Group not found with id: " + groupId));

        for (Long studentId : studentIds) {
            UserEntity studentEntity = userRepository.findById(studentId)
                    .orElseThrow(() -> new IllegalArgumentException("Student not found with id: " + studentId));

            if (!studentEntity.isStudent()) {
                throw new IllegalArgumentException("User with id " + studentId + " is not a student");
            }

            if (studentEntity.getStudentGroup() != null) {
                if (studentEntity.getStudentGroup().getId().equals(groupId)) {
                    log.warn("Student {} is already in this group, skipping", studentId);
                    continue;
                }
                throw new IllegalStateException("Student " + studentId + " is already in group: " +
                    studentEntity.getStudentGroup().getName());
            }

            // Update the owning side of the relationship
            studentEntity.setStudentGroup(groupEntity);
            userRepository.save(studentEntity);
        }

        log.info("{} students added to group {} successfully", studentIds.size(), groupId);
        return queryService.findById(groupId); // Reload to get updated students list
    }

    public StudentGroup removeStudentFromGroup(Long groupId, Long studentId) {
        log.info("Removing student {} from group {}", studentId, groupId);

        UserEntity studentEntity = userRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found with id: " + studentId));

        if (studentEntity.getStudentGroup() == null || !studentEntity.getStudentGroup().getId().equals(groupId)) {
            throw new IllegalArgumentException("Student is not a member of this group");
        }

        // Update the owning side of the relationship
        studentEntity.setStudentGroup(null);
        userRepository.save(studentEntity);

        log.info("Student {} removed from group {} successfully", studentId, groupId);
        return queryService.findById(groupId); // Reload to get updated students list
    }
}
