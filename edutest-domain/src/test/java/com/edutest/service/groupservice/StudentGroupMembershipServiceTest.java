package com.edutest.service.groupservice;

import com.edutest.domain.group.StudentGroup;
import com.edutest.domain.user.User;
import com.edutest.domain.user.UserRole;
import com.edutest.persistence.entity.group.StudentGroupEntity;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.entity.user.UserEntityRole;
import com.edutest.persistence.repository.StudentGroupJpaRepository;
import com.edutest.persistence.repository.UserRepository;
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
class StudentGroupMembershipServiceTest {

    @Mock
    private StudentGroupJpaRepository studentGroupJpaRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private StudentGroupQueryService queryService;

    @Mock
    private StudentGroupCommandService commandService;

    @InjectMocks
    private StudentGroupMembershipService studentGroupMembershipService;

    private UserEntity teacherEntity;
    private UserEntity studentEntity;
    private UserEntity anotherStudentEntity;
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

        anotherStudentEntity = new UserEntity();
        anotherStudentEntity.setId(3L);
        anotherStudentEntity.setUsername("student2");
        anotherStudentEntity.setEmail("student2@test.com");
        anotherStudentEntity.setFirstName("Bob");
        anotherStudentEntity.setLastName("Student");
        anotherStudentEntity.setRole(UserEntityRole.STUDENT);
        anotherStudentEntity.setIsActive(true);
        anotherStudentEntity.setStudentGroup(null);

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
    @DisplayName("addTeacherToGroup tests")
    class AddTeacherToGroupTests {

        @Test
        @DisplayName("Should add teacher to group successfully")
        void shouldAddTeacherToGroup() {
            // Given
            when(queryService.findById(10L)).thenReturn(studentGroup);
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(userMapper.toUser(teacherEntity)).thenReturn(teacherUser);
            when(commandService.persistStudentGroup(any(StudentGroup.class))).thenReturn(studentGroup);

            // When
            StudentGroup result = studentGroupMembershipService.addTeacherToGroup(10L, 1L);

            // Then
            assertThat(result).isNotNull();
            verify(commandService).persistStudentGroup(any(StudentGroup.class));
        }

        @Test
        @DisplayName("Should throw exception when user is not a teacher")
        void shouldThrowExceptionWhenUserIsNotTeacher() {
            // Given
            when(queryService.findById(10L)).thenReturn(studentGroup);
            when(userRepository.findById(2L)).thenReturn(Optional.of(studentEntity));
            when(userMapper.toUser(studentEntity)).thenReturn(studentUser);

            // When/Then
            assertThatThrownBy(() -> studentGroupMembershipService.addTeacherToGroup(10L, 2L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("is not a teacher");
        }

        @Test
        @DisplayName("Should throw exception when teacher already in group")
        void shouldThrowExceptionWhenTeacherAlreadyInGroup() {
            // Given
            studentGroup.getTeachers().add(teacherUser);
            when(queryService.findById(10L)).thenReturn(studentGroup);
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(userMapper.toUser(teacherEntity)).thenReturn(teacherUser);

            // When/Then
            assertThatThrownBy(() -> studentGroupMembershipService.addTeacherToGroup(10L, 1L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("already assigned");
        }
    }

    @Nested
    @DisplayName("removeTeacherFromGroup tests")
    class RemoveTeacherFromGroupTests {

        @Test
        @DisplayName("Should remove teacher from group successfully")
        void shouldRemoveTeacherFromGroup() {
            // Given
            studentGroup.getTeachers().add(teacherUser);
            when(queryService.findById(10L)).thenReturn(studentGroup);
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(userMapper.toUser(teacherEntity)).thenReturn(teacherUser);
            when(commandService.persistStudentGroup(any(StudentGroup.class))).thenReturn(studentGroup);

            // When
            StudentGroup result = studentGroupMembershipService.removeTeacherFromGroup(10L, 1L);

            // Then
            assertThat(result).isNotNull();
            verify(commandService).persistStudentGroup(any(StudentGroup.class));
        }

        @Test
        @DisplayName("Should throw exception when teacher not in group")
        void shouldThrowExceptionWhenTeacherNotInGroup() {
            // Given
            when(queryService.findById(10L)).thenReturn(studentGroup);
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));
            when(userMapper.toUser(teacherEntity)).thenReturn(teacherUser);

            // When/Then
            assertThatThrownBy(() -> studentGroupMembershipService.removeTeacherFromGroup(10L, 1L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("not assigned");
        }
    }

    @Nested
    @DisplayName("addStudentToGroup tests")
    class AddStudentToGroupTests {

        @Test
        @DisplayName("Should add student to group successfully")
        void shouldAddStudentToGroup() {
            // Given
            when(queryService.findById(10L)).thenReturn(studentGroup);
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));
            when(userRepository.findById(2L)).thenReturn(Optional.of(studentEntity));
            when(userRepository.save(any(UserEntity.class))).thenReturn(studentEntity);

            // When
            StudentGroup result = studentGroupMembershipService.addStudentToGroup(10L, 2L);

            // Then
            assertThat(result).isNotNull();
            verify(userRepository).save(any(UserEntity.class));
        }

        @Test
        @DisplayName("Should throw exception when user is not a student")
        void shouldThrowExceptionWhenUserIsNotStudent() {
            // Given
            when(queryService.findById(10L)).thenReturn(studentGroup);
            when(userRepository.findById(1L)).thenReturn(Optional.of(teacherEntity));

            // When/Then
            assertThatThrownBy(() -> studentGroupMembershipService.addStudentToGroup(10L, 1L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("is not a student");
        }

        @Test
        @DisplayName("Should throw exception when student already in this group")
        void shouldThrowExceptionWhenStudentAlreadyInThisGroup() {
            // Given
            studentEntity.setStudentGroup(groupEntity);
            when(queryService.findById(10L)).thenReturn(studentGroup);
            when(userRepository.findById(2L)).thenReturn(Optional.of(studentEntity));

            // When/Then
            assertThatThrownBy(() -> studentGroupMembershipService.addStudentToGroup(10L, 2L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("already in this group");
        }

        @Test
        @DisplayName("Should throw exception when student already in another group")
        void shouldThrowExceptionWhenStudentInAnotherGroup() {
            // Given
            StudentGroupEntity anotherGroup = new StudentGroupEntity();
            anotherGroup.setId(20L);
            anotherGroup.setName("Group B");
            studentEntity.setStudentGroup(anotherGroup);

            when(queryService.findById(10L)).thenReturn(studentGroup);
            when(userRepository.findById(2L)).thenReturn(Optional.of(studentEntity));

            // When/Then
            assertThatThrownBy(() -> studentGroupMembershipService.addStudentToGroup(10L, 2L))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("already in group");
        }
    }

    @Nested
    @DisplayName("addStudentsToGroup tests")
    class AddStudentsToGroupTests {

        @Test
        @DisplayName("Should add multiple students to group successfully")
        void shouldAddMultipleStudentsToGroup() {
            // Given
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));
            when(queryService.findById(10L)).thenReturn(studentGroup);
            when(userRepository.findById(2L)).thenReturn(Optional.of(studentEntity));
            when(userRepository.findById(3L)).thenReturn(Optional.of(anotherStudentEntity));
            when(userRepository.save(any(UserEntity.class))).thenAnswer(i -> i.getArgument(0));

            // When
            StudentGroup result = studentGroupMembershipService.addStudentsToGroup(10L, List.of(2L, 3L));

            // Then
            assertThat(result).isNotNull();
            verify(userRepository, times(2)).save(any(UserEntity.class));
        }

        @Test
        @DisplayName("Should skip student already in this group")
        void shouldSkipStudentAlreadyInThisGroup() {
            // Given
            studentEntity.setStudentGroup(groupEntity);
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));
            when(queryService.findById(10L)).thenReturn(studentGroup);
            when(userRepository.findById(2L)).thenReturn(Optional.of(studentEntity));
            when(userRepository.findById(3L)).thenReturn(Optional.of(anotherStudentEntity));
            when(userRepository.save(any(UserEntity.class))).thenAnswer(i -> i.getArgument(0));

            // When
            StudentGroup result = studentGroupMembershipService.addStudentsToGroup(10L, List.of(2L, 3L));

            // Then
            assertThat(result).isNotNull();
            verify(userRepository, times(1)).save(any(UserEntity.class));
        }
    }

    @Nested
    @DisplayName("removeStudentFromGroup tests")
    class RemoveStudentFromGroupTests {

        @Test
        @DisplayName("Should remove student from group successfully")
        void shouldRemoveStudentFromGroup() {
            // Given
            studentEntity.setStudentGroup(groupEntity);
            when(userRepository.findById(2L)).thenReturn(Optional.of(studentEntity));
            when(userRepository.save(any(UserEntity.class))).thenReturn(studentEntity);
            when(queryService.findById(10L)).thenReturn(studentGroup);

            // When
            StudentGroup result = studentGroupMembershipService.removeStudentFromGroup(10L, 2L);

            // Then
            assertThat(result).isNotNull();
            verify(userRepository).save(any(UserEntity.class));
        }

        @Test
        @DisplayName("Should throw exception when student not in group")
        void shouldThrowExceptionWhenStudentNotInGroup() {
            // Given
            when(userRepository.findById(2L)).thenReturn(Optional.of(studentEntity));

            // When/Then
            assertThatThrownBy(() -> studentGroupMembershipService.removeStudentFromGroup(10L, 2L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("not a member");
        }

        @Test
        @DisplayName("Should throw exception when student in different group")
        void shouldThrowExceptionWhenStudentInDifferentGroup() {
            // Given
            StudentGroupEntity anotherGroup = new StudentGroupEntity();
            anotherGroup.setId(20L);
            anotherGroup.setName("Group B");
            studentEntity.setStudentGroup(anotherGroup);
            when(userRepository.findById(2L)).thenReturn(Optional.of(studentEntity));

            // When/Then
            assertThatThrownBy(() -> studentGroupMembershipService.removeStudentFromGroup(10L, 2L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("not a member");
        }
    }
}
