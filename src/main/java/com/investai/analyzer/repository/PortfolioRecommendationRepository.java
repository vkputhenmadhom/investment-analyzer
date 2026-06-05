package com.investai.analyzer.repository;

import com.investai.analyzer.model.entity.PortfolioRecommendation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PortfolioRecommendationRepository extends JpaRepository<PortfolioRecommendation, Long> {
    List<PortfolioRecommendation> findByUserProfileIdOrderByCreatedAtDesc(Long userProfileId);
    Optional<PortfolioRecommendation> findTopByUserProfileIdOrderByCreatedAtDesc(Long userProfileId);
}
