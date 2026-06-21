package com.edutest.webserver.api.controller;

import com.edutest.api.StudentApi;
import com.edutest.api.model.StudentTestResponse;
import com.edutest.dto.StudentTestDto;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.service.testservice.TestService;
import com.edutest.util.TestMapper;
import com.edutest.commons.SecurityContextHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api")
@Slf4j
public class StudentApiController implements StudentApi {

    private final TestService testService;
    private final SecurityContextHelper securityContextHelper;
    private final TestMapper testMapper;

    @Override
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<StudentTestResponse>> getStudentTests(String timeStatus) {
        UserEntity currentUser = securityContextHelper.getCurrentUserEntity();
        log.info("Getting tests for student={}, timeStatus={}", currentUser.getId(), timeStatus);

        List<StudentTestDto> tests = testService.findAllTestsForStudentWithStatus(
                currentUser.getId(), timeStatus);

        List<StudentTestResponse> response = tests.stream()
                .map(testMapper::toApiStudentTestResponse)
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    @Override
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<StudentTestResponse> getStudentTestById(Long testId) {
        UserEntity currentUser = securityContextHelper.getCurrentUserEntity();
        log.info("Getting test details for student={}, testId={}", currentUser.getId(), testId);

        List<StudentTestDto> tests = testService.findAllTestsForStudentWithStatus(
                currentUser.getId(), "ALL");

        return tests.stream()
                .filter(t -> t.getId().equals(testId))
                .findFirst()
                .map(dto -> ResponseEntity.ok(testMapper.toApiStudentTestResponse(dto)))
                .orElseThrow(() -> new IllegalArgumentException("Test not found or not accessible"));
    }
}
