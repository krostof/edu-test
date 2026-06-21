package com.edutest.service.groupservice;

import com.edutest.domain.group.StudentGroup;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.repository.StudentGroupJpaRepository;
import com.edutest.domain.user.User;
import com.edutest.persistence.repository.UserRepository;
import com.edutest.util.StudentGroupMapper;
import com.edutest.util.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edutest.persistence.entity.group.StudentGroupEntity;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class StudentGroupCommandService {

    private final StudentGroupJpaRepository studentGroupJpaRepository;
    private final StudentGroupMapper studentGroupMapper;
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final StudentGroupQueryService queryService;

    public StudentGroup createStudentGroup(String name, String description, List<Long> teacherIds) {
        log.info("Creating student group: name={}, description={}, teacherIds={}", name, description, teacherIds);

        if (studentGroupJpaRepository.existsByName(name)) {
            throw new IllegalArgumentException("Group with name '" + name + "' already exists");
        }

        List<User> teachers = new ArrayList<>();
        if (teacherIds != null) {
            for (Long teacherId : teacherIds) {
                User teacher = userRepository.findById(teacherId)
                        .map(userMapper::toUser)
                        .orElseThrow(() -> new IllegalArgumentException("Teacher not found with id: " + teacherId));

                if (!teacher.isTeacher()) {
                    throw new IllegalArgumentException("User with id " + teacherId + " is not a teacher");
                }
                teachers.add(teacher);
            }
        }

        StudentGroup studentGroup = StudentGroup.builder()
                .name(name)
                .description(description)
                .teachers(teachers)
                .build();

        StudentGroup savedGroup = persistStudentGroup(studentGroup);
        log.info("Group created successfully with id={}", savedGroup.getId());

        return savedGroup;
    }

    public StudentGroup updateStudentGroup(Long id, String name, String description) {
        log.info("Updating student group: id={}, name={}, description={}", id, name, description);

        StudentGroup existingGroup = queryService.findById(id);

        if (name != null && !name.equals(existingGroup.getName())) {
            if (studentGroupJpaRepository.existsByName(name)) {
                throw new IllegalArgumentException("Group with name '" + name + "' already exists");
            }
            existingGroup.setName(name);
        }

        if (description != null) {
            existingGroup.setDescription(description);
        }

        StudentGroup updatedGroup = persistStudentGroup(existingGroup);
        log.info("Group updated successfully with id={}", updatedGroup.getId());

        return updatedGroup;
    }

    public void deleteStudentGroup(Long id) {
        log.info("Soft-deleting student group with id: {}", id);

        StudentGroupEntity group = studentGroupJpaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Student group not found with id: " + id));

        // Detach students so they return to the "no group" pool (frees up the student_group_id FK),
        // but stamp deletedFromGroupId so restoreGroup can put the still-group-less ones back.
        List<UserEntity> students = userRepository.findStudentsByGroupId(id);
        for (UserEntity student : students) {
            student.setStudentGroup(null);
            student.setDeletedFromGroupId(id);
            userRepository.save(student);
        }

        // Drop assignment links so the group disappears from any test it was assigned to.
        studentGroupJpaRepository.removeGroupFromAllTests(id);

        // Soft delete: keep the row but hide it from every read via @SQLRestriction.
        group.setDeletedAt(LocalDateTime.now());
        studentGroupJpaRepository.save(group);
        log.info("Student group {} soft-deleted successfully ({} students detached)", id, students.size());
    }

    @Transactional(readOnly = true)
    public List<StudentGroup> getDeletedGroups() {
        log.debug("Listing soft-deleted student groups");
        return studentGroupJpaRepository.findAllDeleted().stream()
                .map(studentGroupMapper::toDomain)
                .toList();
    }

    @Transactional
    public StudentGroup restoreGroup(Long id) {
        log.info("Restoring student group with id: {}", id);
        StudentGroup group = studentGroupJpaRepository.findDeletedById(id)
                .map(studentGroupMapper::toDomain)
                .orElseThrow(() -> new IllegalArgumentException("Deleted student group not found with id: " + id));

        studentGroupJpaRepository.restoreById(id);

        // Re-attach students detached on deletion, but skip anyone who has since joined another
        // group (their current membership wins). Clear the marker either way so it can't re-fire.
        // Test-assignment links (test_groups) are intentionally NOT restored: the teacher may have
        // restructured the test while the group was gone — re-injecting it silently would surprise.
        StudentGroupEntity groupEntity = studentGroupJpaRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Group not visible after restore: " + id));
        List<UserEntity> formerMembers = userRepository.findByDeletedFromGroupId(id);
        int reattached = 0;
        for (UserEntity student : formerMembers) {
            if (student.getStudentGroup() == null) {
                student.setStudentGroup(groupEntity);
                reattached++;
            }
            student.setDeletedFromGroupId(null);
            userRepository.save(student);
        }
        log.info("Student group {} restored: {} of {} former students re-attached",
                id, reattached, formerMembers.size());

        // Reload so the response reflects the re-attached members (count, list).
        return studentGroupJpaRepository.findById(id)
                .map(studentGroupMapper::toDomain)
                .orElse(group);
    }

    public StudentGroup persistStudentGroup(StudentGroup studentGroup) {
        StudentGroupEntity entity = studentGroup.getId() != null
                ? studentGroupJpaRepository.findById(studentGroup.getId()).orElseGet(StudentGroupEntity::new)
                : new StudentGroupEntity();

        entity.setName(studentGroup.getName());
        entity.setDescription(studentGroup.getDescription());
        if (studentGroup.getId() != null) {
            entity.setId(studentGroup.getId());
        }

        List<UserEntity> teacherEntities = new ArrayList<>();
        for (User teacher : studentGroup.getTeachers()) {
            UserEntity teacherEntity = userRepository.findById(teacher.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Teacher not found: " + teacher.getId()));
            teacherEntities.add(teacherEntity);
        }
        entity.getTeachers().clear();
        entity.getTeachers().addAll(teacherEntities);

        StudentGroupEntity savedEntity = studentGroupJpaRepository.save(entity);
        return studentGroupMapper.toDomain(savedEntity);
    }
}
