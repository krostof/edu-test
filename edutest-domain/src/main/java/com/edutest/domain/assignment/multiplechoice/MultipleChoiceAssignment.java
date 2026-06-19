package com.edutest.domain.assignment.multiplechoice;


import com.edutest.domain.assignment.Assignment;
import com.edutest.domain.assignment.AssignmentType;
import com.edutest.domain.assignment.ValidationResult;
import com.edutest.domain.assignment.common.ChoiceOption;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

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

    public void addOption(ChoiceOption option) {
        if (option == null) {
            throw new IllegalArgumentException("Option cannot be null");
        }

        this.options = new java.util.ArrayList<>(options);
        this.options.add(option);
        setUpdatedAt(LocalDateTime.now());
    }

    public void removeOption(Long optionId) {
        this.options = options.stream()
                .filter(option -> !option.getId().equals(optionId))
                .collect(Collectors.toList());
        setUpdatedAt(LocalDateTime.now());
    }

    public void updateOption(Long optionId, ChoiceOption newOption) {
        this.options = options.stream()
                .map(option -> option.getId().equals(optionId) ? newOption : option)
                .collect(Collectors.toList());
        setUpdatedAt(LocalDateTime.now());
    }

    public List<ChoiceOption> getCorrectOptions() {
        return options.stream()
                .filter(ChoiceOption::isCorrect)
                .collect(Collectors.toList());
    }

    public List<ChoiceOption> getIncorrectOptions() {
        return options.stream()
                .filter(option -> !option.isCorrect())
                .collect(Collectors.toList());
    }

    public boolean hasCorrectAnswers() {
        return options.stream().anyMatch(ChoiceOption::isCorrect);
    }

    public int getCorrectOptionsCount() {
        return getCorrectOptions().size();
    }

    public int getOptionsCount() {
        return options.size();
    }

    public ChoiceOption findOptionById(Long optionId) {
        return options.stream()
                .filter(option -> option.getId().equals(optionId))
                .findFirst()
                .orElse(null);
    }

    public void setOptions(List<ChoiceOption> newOptions) {
        this.options = newOptions != null ? List.copyOf(newOptions) : List.of();
        setUpdatedAt(LocalDateTime.now());
        validateMultipleChoice();
    }

    // Scoring configuration
    public void enablePartialScoring() {
        this.partialScoring = true;
        setUpdatedAt(LocalDateTime.now());
    }

    public void disablePartialScoring() {
        this.partialScoring = false;
        setUpdatedAt(LocalDateTime.now());
    }

    public void enablePenaltyForWrong() {
        this.penaltyForWrong = true;
        setUpdatedAt(LocalDateTime.now());
    }

    public void disablePenaltyForWrong() {
        this.penaltyForWrong = false;
        setUpdatedAt(LocalDateTime.now());
    }

    public ValidationResult validateConfiguration() {
        if (!hasCorrectAnswers()) {
            return ValidationResult.invalid("Multiple choice assignment must have at least one correct answer");
        }

        if (getCorrectOptionsCount() >= getOptionsCount()) {
            return ValidationResult.invalid("Multiple choice assignment cannot have all options as correct");
        }

        if (getOptionsCount() < 2) {
            return ValidationResult.invalid("Multiple choice assignment must have at least 2 options");
        }

        return ValidationResult.valid();
    }

    private void validateMultipleChoice() {
        if (options == null || options.isEmpty()) {
            return;
        }

        ValidationResult result = validateConfiguration();
        if (result.hasError()) {
            throw new IllegalStateException(result.getErrorMessage());
        }
    }
}