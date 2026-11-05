package com.authplatform.authservice.condidature.repository;


import com.authplatform.authservice.condidature.entity.FormationCandidature;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FormationCandidatureRepository
        extends JpaRepository<FormationCandidature, Long> {
}