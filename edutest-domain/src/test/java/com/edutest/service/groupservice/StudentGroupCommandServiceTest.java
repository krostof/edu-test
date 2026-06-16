package com.edutest.service.groupservice;

import com.edutest.domain.group.StudentGroup;
import com.edutest.domain.user.User;
import com.edutest.domain.user.UserRole;
import com.edutest.persistance.entity.group.StudentGroupEntity;
import com.edutest.persistance.entity.user.UserEntity;
import com.edutest.persistance.entity.user.UserEntityRole;
import com.edutest.persistance.repository.StudentGroupJpaRepository;
import com.edutest.persistance.repository.UserRepository;
import com.edutest.util.StudentGroupMapper;
import com.edutest.util.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StudentGroupCommandServiceTest {

    @Mock
    private StudentGroupJpaRepository studentGroupJpaRepository;

    @Mock
    private StudentGroupMapper studentGroupMapper;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private StudentGroupQueryService queryService;

    @InjectMocks
    private StudentGroupCommandService studentGroupCommandService;

    private UserEntity teacherEntity;
    private UserEntity studentEntity;
    private User teacherUser;
    private User studentUser;
    private StudentGroup studentGroup;
    private StudentGroupEntity groupEntity;

    @BeforeEach
    void setUp() {
        teacherEntity = new UserEntity();
        teacherEntity.setId(1L);
        teacherEntity.setUsername("teacher1");
        teacherEntity.setEmail("teacher@test.com");
        teacherEntity.setFirstName("John");
        teacherEntity.setLastName("Teacher");
        teacherEntity.setRole(UserEntityRole.TEACHER);
        teacherEntity.setIsActive(true);

        studentEntity = new UserEntity();
        studentEntity.setId(2L);
        studentEntity.setUsername("student1");
        studentEntity.setEmail("student@test.com");
        studentEntity.setFirstName("Jane");
        studentEntity.setLastName("Student");
        studentEntity.setRole(UserEntityRole.STUDENT);
        studentEntity.setIsActive(true);
        studentEntity.setStudentGroup(null);

        teacherUser = User.builder()
                .username("teacher1")
                .roles(Set.of(UserRole.TEACHER))
                .build();
        teacherUser.setId(1L);

        studentUser = User.builder()
                .username("student1")
                .roles(Set.of(UserRole.STUDENT))
                .build();
        studentUser.setId(2L);

        studentGroup = StudentGroup.builder()
                .name("Group A")
                .description("First group")
                .teachers(new ArrayList<>())
                .students(new ArrayList<>())
                .build();
        studentGroup.setId(10L);

        groupEntity = new StudentGroupEntity();
        groupEntity.setId(10L);
        groupEntity.setName("Group A");
        groupEntity.setDescription("First group");
    }

    @Nested
    @DisplayName("createStudentGroup tests")
    class CreateStudentGroupTests {

        @Test
        @DisplayName("Should create group successfully without teachers")
        void shouldCreateGroupWithoutTeachers() {
            // Given
            when(studentGroupJpaRepository.existsByName("New Group")).thenReturn(false);
            when(studentGroupJpaRepository.save(any(StudentGroupEntity.class))).thenReturn(groupEntity);
            when(studentGroupMapper.toDomain(groupEntity)).thenReturn(studentGroup);

            // When
            StudentGroup result = studentGroupCommandService.createStudentGroup("New Group", "Description", null);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getName()).isEqualTo("Group A");
            verify(studentGroupJpaRepository).save(any(StudentGroupEntity.class));
        }

        @Test
        @DisplayName("Should create group with teachers")
        void shouldCreateGroupWithTeachers() {
            // Given
            when(studentGroupJpaRepository.existsByName("New Group")).thenReturn(false);
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(userMapper.toUser(teacherEntity)).thenReturn(teacherUser);
            when(studentGroupJpaRepository.save(any(StudentGroupEntity.class))).thenReturn(groupEntity);
            when(studentGroupMapper.toDomain(groupEntity)).thenReturn(studentGroup);

            // When
            StudentGroup result = studentGroupCommandService.createStudentGroup("New Group", "Description", List.of(1L));

            // Then
            assertThat(result).isNotNull();
            verify(studentGroupJpaRepository).save(any(StudentGroupEntity.class));
        }

        @Test
        @DisplayName("Should throw exception when group name already exists")
        void shouldThrowExceptionWhenGroupNameExists() {
            // Given
            when(studentGroupJpaRepository.existsByName("Existing Group")).thenReturn(true);

            // When/Then
            assertThatThrownBy(() -> studentGroupCommandService.createStudentGroup("Existing Group", "Desc", null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("already exists");
        }

        @Test
        @DisplayName("Should throw exception when teacher not found")
        void shouldThrowExceptionWhenTeacherNotFound() {
            // Given
            when(studentGroupJpaRepository.existsByName("New Group")).thenReturn(false);
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> studentGroupCommandService.createStudentGroup("New Group", "Desc", List.of(999L)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Teacher not found");
        }

        @Test
        @DisplayName("Should throw exception when user is not a teacher")
        void shouldThrowExceptionWhenUserIsNotTeacher() {
            // Given
            when(studentGroupJpaRepository.existsByName("New Group")).thenReturn(false);
            when(userRepository.findById(2L)).thenReturn(Optional.of(studentEntity));
            when(userMapper.toUser(studentEntity)).thenReturn(studentUser);

            // When/Then
            assertThatThrownBy(() -> studentGroupCommandService.createStudentGroup("New Group", "Desc", List.of(2L)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("is not a teacher");
        }
    }

    @Nested
    @DisplayName("updateStudentGroup tests")
    class UpdateStudentGroupTests {

        @Test
        @DisplayName("Should update group name successfully")
        void shouldUpdateGroupName() {
            // Given
            when(queryService.findById(10L)).thenReturn(studentGroup);
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));
            when(studentGroupMapper.toDomain(groupEntity)).thenReturn(studentGroup);
            when(studentGroupJpaRepository.existsByName("Updated Name")).thenReturn(false);
            when(studentGroupJpaRepository.save(any(StudentGroupEntity.class))).thenReturn(groupEntity);

            // When
            StudentGroup result = studentGroupCommandService.updateStudentGroup(10L, "Updated Name", null);

            // Then
            assertThat(result).isNotNull();
            verify(studentGroupJpaRepository).save(any(StudentGroupEntity.class));
        }

        @Test
        @DisplayName("Should throw exception when updating to existing name")
        void shouldThrowExceptionWhenUpdatingToExistingName() {
            // Given
            when(queryService.findById(10L)).thenReturn(studentGroup);
            when(studentGroupJpaRepository.existsByName("Existing Name")).thenReturn(true);

            // When/Then
            assertThatThrownBy(() -> studentGroupCommandService.updateStudentGroup(10L, "Existing Name", null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("already exists");
        }

        @Test
        @DisplayName("Should update description only")
        void shouldUpdateDescriptionOnly() {
            // Given
            when(queryService.findById(10L)).thenReturn(studentGroup);
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));
            when(studentGroupMapper.toDomain(groupEntity)).thenReturn(studentGroup);
            when(studentGroupJpaRepository.save(any(StudentGroupEntity.class))).thenReturn(groupEntity);

            // When
            StudentGroup result = studentGroupCommandService.updateStudentGroup(10L, null, "New description");

            // Then
            assertThat(result).isNotNull();
            verify(studentGroupJpaRepository).save(any(StudentGroupEntity.class));
        }
    }

    @Nested
    @DisplayName("deleteStudentGroup tests")
    class DeleteStudentGroupTests {

        @Test
        @DisplayName("Should soft-delete group: set deletedAt, detach students, drop test links")
        void shouldSoftDeleteGroup() {
            // Given a group with one student assigned to it
            studentEntity.setStudentGroup(groupEntity);
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));
            when(userRepository.findStudentsByGroupId(10L)).thenReturn(List.of(studentEntity));

            // When
            studentGroupCommandService.deleteStudentGroup(10L);

            // Then — soft delete must NOT hard-delete; it sets deletedAt and saves the group.
            assertThat(groupEntity.getDeletedAt()).isNotNull();
            verify(studentGroupJpaRepository).save(groupEntity);
            verify(studentGroupJpaRepository, never()).deleteById(any());

            // The student is detached so they return to the "no group" pool, but the former group
            // is stamped so restoreGroup can put them back.
            assertThat(studentEntity.getStudentGroup()).isNull();
            assertThat(studentEntity.getDeletedFromGroupId()).isEqualTo(10L);
            verify(userRepository).save(studentEntity);

            // Assignment links to any test are removed.
            verify(studentGroupJpaRepository).removeGroupFromAllTests(10L);
        }

        @Test
        @DisplayName("Should throw exception when group not found")
        void shouldThrowExceptionWhenGroupNotFoundForDelete() {
            // Given
            when(studentGroupJpaRepository.findById(999L)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> studentGroupCommandService.deleteStudentGroup(999L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Student group not found");
        }
    }

    @Nested
    @DisplayName("restoreGroup tests")
    class RestoreGroupTests {

        @Test
        @DisplayName("Should re-attach a former student who is still group-less and clear the marker")
        void shouldReattachStillGrouplessStudent() {
            // Given — a deleted group whose former student was detached (marker = 10, no current group).
            studentEntity.setStudentGroup(null);
            studentEntity.setDeletedFromGroupId(10L);
            when(studentGroupJpaRepository.findDeletedById(10L)).thenReturn(Optional.of(groupEntity));
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));
            when(studentGroupMapper.toDomain(groupEntity)).thenReturn(studentGroup);
            when(userRepository.findByDeletedFromGroupId(10L)).thenReturn(List.of(studentEntity));

            // When
            studentGroupCommandService.restoreGroup(10L);

            // Then — group row is restored and the student is put back into it; marker is cleared
            // so a future delete/restore cycle can't double-fire.
            verify(studentGroupJpaRepository).restoreById(10L);
            assertThat(studentEntity.getStudentGroup()).isSameAs(groupEntity);
            assertThat(studentEntity.getDeletedFromGroupId()).isNull();
            verify(userRepository).save(studentEntity);
        }

        @Test
        @DisplayName("Should NOT move a former student who has since joined another group, but still clear the marker")
        void shouldNotStealStudentFromCurrentGroup() {
            // Given — student was in group 10 (marker = 10) but has since joined another group.
            StudentGroupEntity otherGroup = new StudentGroupEntity();
            otherGroup.setId(20L);
            studentEntity.setStudentGroup(otherGroup);
            studentEntity.setDeletedFromGroupId(10L);
            when(studentGroupJpaRepository.findDeletedById(10L)).thenReturn(Optional.of(groupEntity));
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));
            when(studentGroupMapper.toDomain(groupEntity)).thenReturn(studentGroup);
            when(userRepository.findByDeletedFromGroupId(10L)).thenReturn(List.of(studentEntity));

            // When
            studentGroupCommandService.restoreGroup(10L);

            // Then — current membership wins; the student stays in the other group. Marker is cleared
            // regardless so it can't re-fire later.
            assertThat(studentEntity.getStudentGroup()).isSameAs(otherGroup);
            assertThat(studentEntity.getDeletedFromGroupId()).isNull();
            verify(userRepository).save(studentEntity);
        }

        @Test
        @DisplayName("Should throw when no deleted group matches the id")
        void shouldThrowWhenDeletedGroupNotFound() {
            // Given
            when(studentGroupJpaRepository.findDeletedById(999L)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> studentGroupCommandService.restoreGroup(999L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Deleted student group not found");
            verify(studentGroupJpaRepository, never()).restoreById(any());
        }
    }
}
