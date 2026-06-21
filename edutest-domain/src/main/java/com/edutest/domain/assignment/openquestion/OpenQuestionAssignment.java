package com.edutest.domain.assignment.openquestion;

import com.edutest.domain.assignment.Assignment;
import com.edutest.domain.assignment.AssignmentType;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder(toBuilder = true)
public class OpenQuestionAssignment extends Assignment {

    private Integer maxLength;

    private Integer minLength;

    private String sampleAnswer;

    private String gradingRubric;

    private Boolean allowHtml = false;

    private Boolean caseSensitive = false;

    @Override
    public AssignmentType getType() {
        return AssignmentType.OPEN_QUESTION;
    }

    @Override
    public boolean supportsAttachments() {
        return false;
    }
}
