package com.edutest.service.testservice;

import com.edutest.dto.StudentTestDto;
import com.edutest.persistance.entity.test.TestAttemptEntity;
import com.edutest.persistance.entity.test.TestEntity;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Assembles the student-facing {@link StudentTestDto} from a {@link TestEntity} and the student's
 * attempt (if any). Time status (PAST/UPCOMING/ACTIVE) is computed against the supplied {@code now}
 * so the caller controls the clock and the result is deterministic.
 */
@Component
public class StudentTestDtoMapper {

    public StudentTestDto toStudentTestDto(TestEntity testEntity, TestAttemptEntity attempt, LocalDateTime now) {
        StudentTestDto dto = new StudentTestDto();
        dto.setId(testEntity.getId());
        dto.setTitle(testEntity.getTitle());
        dto.setDescription(testEntity.getDescription());
        dto.setStartDate(testEntity.getStartDate());
        dto.setEndDate(testEntity.getEndDate());
        dto.setTimeLimit(testEntity.getTimeLimit());
        dto.setAllowNavigation(testEntity.getAllowNavigation());
        dto.setAssignmentCount(testEntity.getAssignmentEntities() != null ? testEntity.getAssignmentEntities().size() : 0);

        // Calculate time status
        if (testEntity.getEndDate().isBefore(now)) {
            dto.setTimeStatus("PAST");
        } else if (testEntity.getStartDate().isAfter(now)) {
            dto.setTimeStatus("UPCOMING");
        } else {
            dto.setTimeStatus("ACTIVE");
        }

        // Calculate attempt status
        if (attempt == null) {
            dto.setAttemptStatus("NOT_STARTED");
        } else if (attempt.getIsCompleted()) {
            dto.setAttemptStatus("COMPLETED");
            dto.setAttemptId(attempt.getId());
            dto.setAttemptStartedAt(attempt.getStartedAt());
            dto.setAttemptFinishedAt(attempt.getFinishedAt());
            dto.setScore(attempt.getScore());
        } else {
            dto.setAttemptStatus("IN_PROGRESS");
            dto.setAttemptId(attempt.getId());
            dto.setAttemptStartedAt(attempt.getStartedAt());
        }

        // Calculate max score
        if (testEntity.getAssignmentEntities() != null) {
            float maxScore = (float) testEntity.getAssignmentEntities().stream()
                    .mapToDouble(a -> a.getPoints() != null ? a.getPoints() : 0)
                    .sum();
            dto.setMaxScore(maxScore);
        }

        // Creator name
        if (testEntity.getCreatedBy() != null) {
            dto.setCreatedByName(testEntity.getCreatedBy().getFullName());
        }

        return dto;
    }
}
