package com.edutest.domain.assignment.multiplechoice;


import com.edutest.domain.assignment.Assignment;
import com.edutest.domain.assignment.AssignmentType;
import com.edutest.domain.assignment.common.ChoiceOption;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.List;

/**
 * Domain model dla zadania wielokrotnego wyboru
 */
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder(toBuilder = true)
public class MultipleChoiceAssignment extends Assignment {

    @Builder.Default
    private List<ChoiceOption> options = List.of();

    @Builder.Default
    private boolean randomizeOptions = false;

    @Builder.Default
    private boolean partialScoring = false;

    @Builder.Default
    private boolean penaltyForWrong = false;

    @Override
    public AssignmentType getType() {
        return AssignmentType.MULTIPLE_CHOICE;
    }

    @Override
    public boolean supportsAttachments() {
        return true;
    }
}
