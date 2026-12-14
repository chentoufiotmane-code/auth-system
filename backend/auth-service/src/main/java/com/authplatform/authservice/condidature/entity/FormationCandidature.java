package com.authplatform.authservice.condidature.entity;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "formation_candidatures",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_candidature_formation_type",
                columnNames = {"candidature_id", "formation_type"}
        )
)
public class FormationCandidature {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidature_id", nullable = false)
    private Candidature candidature;

    @Enumerated(EnumType.STRING)
    @Column(name = "formation_type", nullable = false)
    private FormationType formationType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CandidatureStatus status = CandidatureStatus.UNDER_REVIEW;

    @OneToMany(
            mappedBy = "formationCandidature",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<CandidatureChoix> choix = new ArrayList<>();

    public FormationCandidature() {
    }

    public void addChoix(CandidatureChoix choix) {
        this.choix.add(choix);
        choix.setFormationCandidature(this);
    }

    // Getters and setters

    public Long getId() {
        return id;
    }

    public Candidature getCandidature() {
        return candidature;
    }

    public void setCandidature(Candidature candidature) {
        this.candidature = candidature;
    }

    public FormationType getFormationType() {
        return formationType;
    }

    public void setFormationType(FormationType formationType) {
        this.formationType = formationType;
    }

    public CandidatureStatus getStatus() {
        return status;
    }

    public void setStatus(CandidatureStatus status) {
        this.status = status;
    }

    public List<CandidatureChoix> getChoix() {
        return choix;
    }
}