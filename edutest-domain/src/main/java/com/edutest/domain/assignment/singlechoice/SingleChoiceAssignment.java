package com.edutest.domain.assignment.singlechoice;

import com.edutest.domain.assignment.Assignment;
import com.edutest.domain.assignment.AssignmentType;
import com.edutest.domain.assignment.common.ChoiceOption;
import lombok.*;
import lombok.experimental.SuperBuilder;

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
}
