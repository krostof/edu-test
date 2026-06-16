package com.edutest.service.groupservice;

import com.edutest.domain.group.StudentGroup;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.domain.user.User;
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
@Transactional
public class StudentGroupService {

    private final StudentGroupQueryService queryService;
    private final StudentGroupCommandService commandService;
    private final StudentGroupMembershipService membershipService;

    public StudentGroup createStudentGroup(String name, String description, List<Long> teacherIds) {
        return commandService.createStudentGroup(name, description, teacherIds);
    }

    @Transactional(readOnly = true)
    public StudentGroup findById(Long id) {
        return queryService.findById(id);
    }

    @Transactional(readOnly = true)
    public List<StudentGroup> findByTeacher(Long teacherId) {
        return queryService.findByTeacher(teacherId);
    }

    @Transactional(readOnly = true)
    public Optional<StudentGroup> findByStudent(Long studentId) {
        return queryService.findByStudent(studentId);
    }

    @Transactional(readOnly = true)
    public Page<StudentGroup> findAll(Pageable pageable) {
        return queryService.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public List<StudentGroup> findGroupsForUser(UserEntity currentUser) {
        return queryService.findGroupsForUser(currentUser);
    }

    @Transactional(readOnly = true)
    public Page<StudentGroup> findByTeacher(Long teacherId, Pageable pageable) {
        return queryService.findByTeacher(teacherId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<StudentGroup> searchGroups(String searchTerm, Pageable pageable) {
        return queryService.searchGroups(searchTerm, pageable);
    }

    public StudentGroup updateStudentGroup(Long id, String name, String description) {
        return commandService.updateStudentGroup(id, name, description);
    }

    public void deleteStudentGroup(Long id) {
        commandService.deleteStudentGroup(id);
    }

    @Transactional(readOnly = true)
    public List<StudentGroup> getDeletedGroups() {
        return commandService.getDeletedGroups();
    }

    @Transactional
    public StudentGroup restoreGroup(Long id) {
        return commandService.restoreGroup(id);
    }

    public StudentGroup addTeacherToGroup(Long groupId, Long teacherId) {
        return membershipService.addTeacherToGroup(groupId, teacherId);
    }

    public StudentGroup removeTeacherFromGroup(Long groupId, Long teacherId) {
        return membershipService.removeTeacherFromGroup(groupId, teacherId);
    }

    public StudentGroup addStudentToGroup(Long groupId, Long studentId) {
        return membershipService.addStudentToGroup(groupId, studentId);
    }

    public StudentGroup addStudentsToGroup(Long groupId, List<Long> studentIds) {
        return membershipService.addStudentsToGroup(groupId, studentIds);
    }

    public StudentGroup removeStudentFromGroup(Long groupId, Long studentId) {
        return membershipService.removeStudentFromGroup(groupId, studentId);
    }

    @Transactional(readOnly = true)
    public List<User> getGroupStudents(Long groupId) {
        return queryService.getGroupStudents(groupId);
    }

    @Transactional(readOnly = true)
    public List<User> getGroupTeachers(Long groupId) {
        return queryService.getGroupTeachers(groupId);
    }

    @Transactional(readOnly = true)
    public int getGroupStudentCount(Long groupId) {
        return queryService.getGroupStudentCount(groupId);
    }

    @Transactional(readOnly = true)
    public boolean isStudentInGroup(Long groupId, Long studentId) {
        return queryService.isStudentInGroup(groupId, studentId);
    }
}
