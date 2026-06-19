package com.edutest.domain.assignment.singlechoice;

import com.edutest.domain.assignment.Assignment;
import com.edutest.domain.assignment.AssignmentType;
import com.edutest.domain.assignment.common.ChoiceOption;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class SingleChoiceAssignment extends Assignment {

    @Builder.Default
    private List<ChoiceOption> options = List.of();

    @Builder.Default
    private boolean randomizeOptions = false;


    @Override
    public AssignmentType getType() {
        return AssignmentType.SINGLE_CHOICE;
    }

    @Override
    public boolean supportsAttachments() {
        return true;
    }

    public ChoiceOption getCorrectOption() {
        return options.stream()
                .filter(ChoiceOption::isCorrect)
                .findFirst()
                .orElse(null);
    }

    public List<ChoiceOption> getCorrectOptions() {
        return options.stream()
                .filter(ChoiceOption::isCorrect)
                .toList();
    }

    public boolean hasCorrectAnswer() {
        return options.stream().anyMatch(ChoiceOption::isCorrect);
    }

    public int getOptionsCount() {
        return options.size();
    }
}