package com.investai.analyzer.service.impl;

import com.investai.analyzer.model.dto.UserProfileRequest;
import com.investai.analyzer.model.entity.UserProfile;
import com.investai.analyzer.repository.UserProfileRepository;
import com.investai.analyzer.service.UserProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserProfileServiceImpl implements UserProfileService {

    private final UserProfileRepository userProfileRepository;

    @Override
    @Transactional
    public UserProfile createOrUpdate(UserProfileRequest request) {
        UserProfile profile = userProfileRepository.findByEmail(request.getEmail())
            .orElseGet(() -> UserProfile.builder().email(request.getEmail()).build());

        profile.setName(request.getName());
        profile.setAge(request.getAge());
        if (request.getRiskProfile() != null)         profile.setRiskProfile(request.getRiskProfile());
        if (request.getInvestmentHorizonYears() != null) profile.setInvestmentHorizonYears(request.getInvestmentHorizonYears());

        return userProfileRepository.save(profile);
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfile getByEmail(String email) {
        return userProfileRepository.findByEmail(email)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + email));
    }
}
