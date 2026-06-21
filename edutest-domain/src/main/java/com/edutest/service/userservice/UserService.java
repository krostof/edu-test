package com.edutest.service.userservice;

import com.edutest.api.model.UserProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {

    private final UserAccountService userAccountService;

    public UserProfile updateUserProfile(Long userId, String firstName, String lastName, String email) {
        return userAccountService.updateUserProfile(userId, firstName, lastName, email);
    }
}
