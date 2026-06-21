package com.edutest.util;

import com.edutest.api.model.Assignment;
import com.edutest.api.model.AssignmentResponse;
import com.edutest.api.model.ChoiceOptionRequest;
import com.edutest.api.model.ChoiceOptionResponse;
import com.edutest.api.model.TestCaseRequest;
import com.edutest.api.model.TestCaseResponse;
import com.edutest.domain.assignment.coding.CodingAssignment;
import com.edutest.domain.assignment.coding.TestCase;
import com.edutest.domain.assignment.common.ChoiceOption;
import com.edutest.domain.assignment.multiplechoice.MultipleChoiceAssignment;
import com.edutest.domain.assignment.openquestion.OpenQuestionAssignment;
import com.edutest.domain.assignment.singlechoice.SingleChoiceAssignment;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class AssignmentApiMapper {

    /**
     * Maps domain Assignment to API AssignmentResponse model
     */
    public AssignmentResponse toApiResponse(com.edutest.domain.assignment.Assignment assignment) {
        AssignmentResponse resp = new AssignmentResponse();
        resp.setId(assignment.getId());
        resp.setType(assignment.getType().name());
        resp.setTitle(assignment.getTitle());
        resp.setDescription(assignment.getDescription());
        resp.setOrderNumber(assignment.getOrderNumber());
        resp.setPoints(assignment.getPoints());
        resp.setIsAttachmentAllowed(assignment.getIsAttachmentAllowed());

        if (assignment instanceof SingleChoiceAssignment sc) {
            resp.setOptions(mapOptionsToApi(sc.getOptions()));
            resp.setRandomizeOptions(sc.isRandomizeOptions());
        } else if (assignment instanceof MultipleChoiceAssignment mc) {
            resp.setOptions(mapOptionsToApi(mc.getOptions()));
            resp.setRandomizeOptions(mc.isRandomizeOptions());
            resp.setPartialScoring(mc.isPartialScoring());
            resp.setPenaltyForWrong(mc.isPenaltyForWrong());
        } else if (assignment instanceof OpenQuestionAssignment oq) {
            resp.setMinLength(oq.getMinLength());
            resp.setMaxLength(oq.getMaxLength());
            resp.setSampleAnswer(oq.getSampleAnswer());
            resp.setGradingRubric(oq.getGradingRubric());
            resp.setAllowHtml(oq.getAllowHtml());
        } else if (assignment instanceof CodingAssignment ca) {
            resp.setTimeLimitMs(ca.getTimeLimitMs());
            resp.setMemoryLimitMb(ca.getMemoryLimitMb());
            resp.setAllowedLanguages(ca.getAllowedLanguages());
            resp.setStarterCode(ca.getStarterCode());
            resp.setSolutionTemplate(ca.getSolutionTemplate());
            resp.setTestCases(mapTestCasesToApi(ca.getTestCases()));
        }

        return resp;
    }

    /**
     * Maps API ChoiceOptionRequest to domain ChoiceOption
     */
    public ChoiceOption toChoiceOption(ChoiceOptionRequest dto) {
        return ChoiceOption.builder()
                .optionText(dto.getOptionText())
                .correct(Boolean.TRUE.equals(dto.getCorrect()))
                .orderNumber(dto.getOrderNumber())
                .explanation(dto.getExplanation())
                .build();
    }

    public List<ChoiceOption> toChoiceOptions(List<ChoiceOptionRequest> dtos) {
        if (dtos == null) {
            return Collections.emptyList();
        }
        List<ChoiceOption> options = new ArrayList<>();
        for (int i = 0; i < dtos.size(); i++) {
            ChoiceOption option = toChoiceOption(dtos.get(i));
            if (option.getOrderNumber() == null) {
                option = option.withOrderNumber(i + 1);
            }
            options.add(option);
        }
        return options;
    }

    public List<TestCase> toTestCases(List<TestCaseRequest> dtos) {
        if (dtos == null) {
            return Collections.emptyList();
        }
        return dtos.stream().map(this::toTestCase).collect(Collectors.toList());
    }

    /**
     * Maps API TestCaseRequest to domain TestCase
     */
    public TestCase toTestCase(TestCaseRequest dto) {
        return TestCase.builder()
                .inputData(dto.getInputData())
                .expectedOutput(dto.getExpectedOutput())
                .isPublic(dto.getIsPublic() != null ? dto.getIsPublic() : false)
                .description(dto.getDescription())
                .weight(dto.getWeight() != null ? dto.getWeight().floatValue() : null)
                .build();
    }

    public Assignment toApiAssignment(com.edutest.domain.assignment.Assignment assignment) {
        Assignment api = new Assignment();
        api.setId(assignment.getId());
        api.setType(assignment.getType().name());
        api.setTitle(assignment.getTitle());
        api.setDescription(assignment.getDescription());
        api.setOrderNumber(assignment.getOrderNumber());
        if (assignment.getPoints() != null) {
            api.setPoints(assignment.getPoints());
        }
        return api;
    }

    private List<ChoiceOptionResponse> mapOptionsToApi(List<ChoiceOption> options) {
        if (options == null) return null;
        return options.stream().map(this::toChoiceOptionResponse).collect(Collectors.toList());
    }

    private ChoiceOptionResponse toChoiceOptionResponse(ChoiceOption option) {
        ChoiceOptionResponse resp = new ChoiceOptionResponse();
        resp.setId(option.getId());
        resp.setOptionText(option.getOptionText());
        resp.setCorrect(option.isCorrect());
        resp.setOrderNumber(option.getOrderNumber());
        resp.setExplanation(option.getExplanation());
        return resp;
    }

    private List<TestCaseResponse> mapTestCasesToApi(List<TestCase> testCases) {
        if (testCases == null) return null;
        return testCases.stream().map(this::toTestCaseResponse).collect(Collectors.toList());
    }

    private TestCaseResponse toTestCaseResponse(TestCase tc) {
        TestCaseResponse resp = new TestCaseResponse();
        resp.setId(tc.getId());
        resp.setInputData(tc.getInputData());
        resp.setExpectedOutput(tc.getExpectedOutput());
        resp.setIsPublic(tc.getIsPublic());
        resp.setDescription(tc.getDescription());
        resp.setWeight(tc.getWeight() != null ? tc.getWeight().intValue() : null);
        return resp;
    }
}
