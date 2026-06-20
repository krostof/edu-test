package com.edutest.domain.assignment.common;

import lombok.*;

@Data
@Builder
@With
@NoArgsConstructor
@AllArgsConstructor
@Getter
public class ChoiceOption {

    private Long id;
    private Long assignmentId;
    private String optionText;
    private boolean correct;
    private Integer orderNumber;
    private String explanation;
    private Long version;
}