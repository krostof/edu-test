package com.edutest.service.groupservice;

import com.edutest.domain.group.StudentGroup;
import com.edutest.domain.user.User;
import com.edutest.domain.user.UserRole;
import com.edutest.persistence.entity.group.StudentGroupEntity;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.entity.user.UserEntityRole;
import com.edutest.persistence.repository.StudentGroupJpaRepository;
import com.edutest.persistence.repository.UserRepository;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StudentGroupQueryServiceTest {

    @Mock
    private StudentGroupJpaRepository studentGroupJpaRepository;

    @Mock
    private StudentGroupMapper studentGroupMapper;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private StudentGroupQueryService studentGroupQueryService;

    private UserEntity studentEntity;
    private User studentUser;
    private StudentGroup studentGroup;
    private StudentGroupEntity groupEntity;

    @BeforeEach
    void setUp() {
        studentEntity = new UserEntity();
        studentEntity.setId(2L);
        studentEntity.setUsername("student1");
        studentEntity.setEmail("student@test.com");
        studentEntity.setFirstName("Jane");
        studentEntity.setLastName("Student");
        studentEntity.setRole(UserEntityRole.STUDENT);
        studentEntity.setIsActive(true);
        studentEntity.setStudentGroup(null);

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
    @DisplayName("findById tests")
    class FindByIdTests {

        @Test
        @DisplayName("Should find group by id")
        void shouldFindGroupById() {
            // Given
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));
            when(studentGroupMapper.toDomain(groupEntity)).thenReturn(studentGroup);

            // When
            StudentGroup result = studentGroupQueryService.findById(10L);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getName()).isEqualTo("Group A");
        }

        @Test
        @DisplayName("Should throw exception when group not found")
        void shouldThrowExceptionWhenGroupNotFound() {
            // Given
            when(studentGroupJpaRepository.findById(999L)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> studentGroupQueryService.findById(999L))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Student group not found");
        }
    }

    @Nested
    @DisplayName("getGroupStudents and getGroupTeachers tests")
    class GetGroupMembersTests {

        @Test
        @DisplayName("Should get group students")
        void shouldGetGroupStudents() {
            // Given
            studentGroup.getStudents().add(studentUser);
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));
            when(studentGroupMapper.toDomain(groupEntity)).thenReturn(studentGroup);

            // When
            List<User> result = studentGroupQueryService.getGroupStudents(10L);

            // Then
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getUsername()).isEqualTo("student1");
        }

        @Test
        @DisplayName("Should get group teachers")
        void shouldGetGroupTeachers() {
            // Given
            studentGroup.getTeachers().add(User.builder().username("teacher1").build());
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));
            when(studentGroupMapper.toDomain(groupEntity)).thenReturn(studentGroup);

            // When
            List<User> result = studentGroupQueryService.getGroupTeachers(10L);

            // Then
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getUsername()).isEqualTo("teacher1");
        }

        @Test
        @DisplayName("Should return empty list when no students")
        void shouldReturnEmptyListWhenNoStudents() {
            // Given
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));
            when(studentGroupMapper.toDomain(groupEntity)).thenReturn(studentGroup);

            // When
            List<User> result = studentGroupQueryService.getGroupStudents(10L);

            // Then
            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("isStudentInGroup tests")
    class IsStudentInGroupTests {

        @Test
        @DisplayName("Should return true when student is in group")
        void shouldReturnTrueWhenStudentInGroup() {
            // Given
            studentGroup.getStudents().add(studentUser);
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));
            when(studentGroupMapper.toDomain(groupEntity)).thenReturn(studentGroup);
            when(userRepository.findById(2L)).thenReturn(Optional.of(studentEntity));
            when(userMapper.toUser(studentEntity)).thenReturn(studentUser);

            // When
            boolean result = studentGroupQueryService.isStudentInGroup(10L, 2L);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should return false when student is not in group")
        void shouldReturnFalseWhenStudentNotInGroup() {
            // Given
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));
            when(studentGroupMapper.toDomain(groupEntity)).thenReturn(studentGroup);
            when(userRepository.findById(2L)).thenReturn(Optional.of(studentEntity));
            when(userMapper.toUser(studentEntity)).thenReturn(studentUser);

            // When
            boolean result = studentGroupQueryService.isStudentInGroup(10L, 2L);

            // Then
            assertThat(result).isFalse();
        }
    }

    @Nested
    @DisplayName("getGroupStudentCount tests")
    class GetGroupStudentCountTests {

        @Test
        @DisplayName("Should return correct student count")
        void shouldReturnCorrectStudentCount() {
            // Given
            studentGroup.getStudents().add(studentUser);
            studentGroup.getStudents().add(User.builder().username("student2").build());
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));
            when(studentGroupMapper.toDomain(groupEntity)).thenReturn(studentGroup);

            // When
            int result = studentGroupQueryService.getGroupStudentCount(10L);

            // Then
            assertThat(result).isEqualTo(2);
        }

        @Test
        @DisplayName("Should return zero when no students")
        void shouldReturnZeroWhenNoStudents() {
            // Given
            when(studentGroupJpaRepository.findById(10L)).thenReturn(Optional.of(groupEntity));
            when(studentGroupMapper.toDomain(groupEntity)).thenReturn(studentGroup);

            // When
            int result = studentGroupQueryService.getGroupStudentCount(10L);

            // Then
            assertThat(result).isEqualTo(0);
        }
    }
}
