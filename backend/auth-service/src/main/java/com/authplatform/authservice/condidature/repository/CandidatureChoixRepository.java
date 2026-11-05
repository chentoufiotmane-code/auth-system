package com.authplatform.authservice.condidature.repository;

import com.authplatform.authservice.condidature.entity.CandidatureChoix;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CandidatureChoixRepository
        extends JpaRepository<CandidatureChoix, Long> {
}