package com.edutest.domain.test;

import com.edutest.domain.assignment.Assignment;
import com.edutest.domain.group.StudentGroup;
import com.edutest.domain.user.User;
import com.edutest.domain.common.DomainEntity;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Test extends DomainEntity {

    private String title;

    private String description;

    private LocalDateTime startDate;

    private LocalDateTime endDate;

    private Integer timeLimit;

    @Builder.Default
    private Boolean allowNavigation = true;

    @Builder.Default
    private Boolean randomizeOrder = false;

    private User createdBy;

    @Builder.Default
    private List<StudentGroup> assignedGroups = new ArrayList<>();

    @Builder.Default
    private List<Assignment> assignments = new ArrayList<>();

    @Builder.Default
    private List<TestAttempt> attempts = new ArrayList<>();

    public boolean isActive() {
        LocalDateTime now = LocalDateTime.now();
        return now.isAfter(startDate) && now.isBefore(endDate);
    }

    public boolean isAvailableForStudent(User student) {
        if (!student.isStudent() || !isActive()) {
            return false;
        }

        return assignedGroups.stream()
                .anyMatch(group -> group.containsStudent(student));
    }

}
