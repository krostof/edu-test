package com.edutest.util;

import com.edutest.api.model.StudentGroupDetails;
import com.edutest.domain.group.StudentGroup;
import com.edutest.domain.user.User;
import com.edutest.persistence.entity.group.StudentGroupEntity;
import com.edutest.persistence.entity.user.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class StudentGroupMapper {

    private final UserMapper userMapper;

    public StudentGroup toDomain(StudentGroupEntity entity) {
        if (entity == null) {
            return null;
        }

        List<User> teachers = new ArrayList<>();
        if (entity.getTeachers() != null) {
            for (UserEntity teacherEntity : entity.getTeachers()) {
                teachers.add(userMapper.toUser(teacherEntity));
            }
        }

        List<User> students = new ArrayList<>();
        if (entity.getStudents() != null) {
            for (UserEntity studentEntity : entity.getStudents()) {
                students.add(userMapper.toUser(studentEntity));
            }
        }

        StudentGroup domain = StudentGroup.builder()
                .name(entity.getName())
                .description(entity.getDescription())
                .teachers(teachers)
                .students(students)
                .build();
        domain.setId(entity.getId());

        return domain;
    }

    public com.edutest.api.model.StudentGroup toApiStudentGroup(StudentGroup domain) {
        com.edutest.api.model.StudentGroup api = new com.edutest.api.model.StudentGroup();
        api.setId(domain.getId());
        api.setName(domain.getName());
        api.setDescription(domain.getDescription());

        if (domain.getTeachers() != null) {
            api.setTeachers(domain.getTeachers().stream()
                    .map(userMapper::toUserProfile)
                    .collect(Collectors.toList()));
        }

        return api;
    }

    public StudentGroupDetails toApiStudentGroupDetails(StudentGroup domain) {
        StudentGroupDetails details = new StudentGroupDetails();
        details.setId(domain.getId());
        details.setName(domain.getName());
        details.setDescription(domain.getDescription());

        if (domain.getTeachers() != null) {
            details.setTeachers(domain.getTeachers().stream()
                    .map(userMapper::toUserProfile)
                    .collect(Collectors.toList()));
        }

        if (domain.getStudents() != null) {
            details.setStudents(domain.getStudents().stream()
                    .map(userMapper::toUserProfile)
                    .collect(Collectors.toList()));
        }

        return details;
    }
}
