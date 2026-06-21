package com.edutest.service.testservice;

import com.edutest.domain.test.Test;
import com.edutest.persistence.entity.user.UserEntity;
import com.edutest.persistence.repository.StudentGroupJpaRepository;
import com.edutest.persistence.repository.TestRepository;
import com.edutest.persistence.repository.UserRepository;
import com.edutest.util.TestMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TestQueryService {

    private final TestRepository testRepository;
    private final UserRepository userRepository;
    private final StudentGroupJpaRepository studentGroupJpaRepository;
    private final TestMapper testMapper;

    public Test findById(Long id) {
        log.debug("Finding test by id: {}", id);
        return testRepository.findById(id)
                .map(testMapper::toDomain)
                .orElseThrow(() -> new IllegalArgumentException("Test not found with id: " + id));
    }

    public List<Test> findByCreatedBy(Long createdById) {
        log.debug("Finding tests by creator id: {}", createdById);
        UserEntity creatorEntity = userRepository.findById(createdById)
                .orElseThrow(() -> new IllegalArgumentException("Creator not found with id: " + createdById));

        return testRepository.findByCreatedBy(creatorEntity).stream()
                .map(testMapper::toDomain)
                .collect(Collectors.toList());
    }

    public List<Test> findTestsByGroup(Long groupId) {
        log.debug("Finding tests by group: {}", groupId);
        if (!studentGroupJpaRepository.existsById(groupId)) {
            throw new IllegalArgumentException("Group not found with id: " + groupId);
        }

        return testRepository.findTestsByGroupId(groupId).stream()
                .map(testMapper::toDomain)
                .collect(Collectors.toList());
    }
}
