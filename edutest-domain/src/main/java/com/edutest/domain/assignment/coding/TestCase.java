package com.edutest.domain.assignment.coding;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TestCase {

    private Long id;
    private CodingAssignment assignment;
    private String inputData;
    private String expectedOutput;

    @Builder.Default
    private Boolean isPublic = false;

    private String description;
    private Float weight;
    private Long version;
}