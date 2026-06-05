package com.investai.analyzer.service;

import com.investai.analyzer.model.dto.UserProfileRequest;
import com.investai.analyzer.model.entity.UserProfile;

public interface UserProfileService {
    UserProfile createOrUpdate(UserProfileRequest request);
    UserProfile getByEmail(String email);
}
