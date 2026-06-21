package com.edutest.persistence.entity.assignment.coding;

import com.edutest.persistence.entity.assignment.AssignmentEntity;
import com.edutest.persistence.entity.assignment.AssignmentType;
import com.edutest.persistence.entity.test.TestCaseResultEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Entity
@DiscriminatorValue("CODING")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CodingAssignmentEntity extends AssignmentEntity {

    @Column(name = "time_limit_ms")
    private Integer timeLimitMs;

    @Column(name = "memory_limit_mb")
    private Integer memoryLimitMb;

    @Column(name = "allowed_languages", length = 500)
    private String allowedLanguagesStr;

    @Column(name = "starter_code", length = 5000)
    private String starterCode;

    @Column(name = "solution_template", length = 5000)
    private String solutionTemplate;

    @OneToMany(mappedBy = "assignment", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<TestCaseEntity> testCases = new ArrayList<>();


    @Override
    public AssignmentType getType() {
        return AssignmentType.CODING;
    }

    @Override
    public boolean isValidAnswer(String answer) {
        return answer != null && !answer.trim().isEmpty();
    }

    @Override
    public float calculateScore(String answer) {
        return 0.0f;
    }

    public List<String> getAllowedLanguagesList() {
        if (allowedLanguagesStr == null || allowedLanguagesStr.isEmpty()) {
            return List.of();
        }
        return Arrays.stream(allowedLanguagesStr.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public boolean isLanguageAllowed(String language) {
        if (language == null) {
            return false;
        }
        List<String> allowed = getAllowedLanguagesList();
        if (allowed.isEmpty()) {
            return true;
        }
        return allowed.stream().anyMatch(l -> l.equalsIgnoreCase(language.trim()));
    }
}
