package com.edutest.domain.assignment.coding;

import com.edutest.domain.assignment.Assignment;
import com.edutest.domain.assignment.AssignmentType;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder(toBuilder = true)
public class CodingAssignment extends Assignment {

    private Integer timeLimitMs;
    private Integer memoryLimitMb;
    private String allowedLanguages;
    private String starterCode;
    private String solutionTemplate;

    @Builder.Default
    private List<TestCase> testCases = List.of();


    @Override
    public AssignmentType getType() {
        return AssignmentType.CODING;
    }

    @Override
    public boolean supportsAttachments() {
        return false;
    }
}
