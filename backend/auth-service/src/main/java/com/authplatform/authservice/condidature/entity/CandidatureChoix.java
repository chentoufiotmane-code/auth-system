package com.authplatform.authservice.condidature.entity;

import com.authplatform.authservice.filiere.Filiere;
import com.authplatform.authservice.professor.ProfessorProfile;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "candidature_choix",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_formation_filiere",
                columnNames = {"formation_candidature_id", "filiere_id"}
        )
)
public class CandidatureChoix {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "formation_candidature_id", nullable = false)
    private FormationCandidature formationCandidature;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "filiere_id", nullable = false)
    private Filiere filiere;

    @Column(name = "ordre")
    private Integer ordre;

    /**
     * Decision for this specific choice. Nullable on purpose: rows created
     * before the column existed have a null value and are treated as
     * {@link CandidatureStatus#UNDER_REVIEW}.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20)
    private CandidatureStatus status;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decided_by_professor_id")
    private ProfessorProfile decidedBy;

    /**
     * Reason provided when the choice is rejected. Null for non-rejected decisions.
     */
    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    public CandidatureChoix() {
    }

    /**
     * Status to use when displaying this choice, treating legacy null values
     * as UNDER_REVIEW.
     */
    public CandidatureStatus effectiveStatus() {
        return status != null ? status : CandidatureStatus.UNDER_REVIEW;
    }

    public Long getId() {
        return id;
    }

    public FormationCandidature getFormationCandidature() {
        return formationCandidature;
    }

    public void setFormationCandidature(
            FormationCandidature formationCandidature) {
        this.formationCandidature = formationCandidature;
    }

    public Filiere getFiliere() {
        return filiere;
    }

    public void setFiliere(Filiere filiere) {
        this.filiere = filiere;
    }

    public Integer getOrdre() {
        return ordre;
    }

    public void setOrdre(Integer ordre) {
        this.ordre = ordre;
    }

    public CandidatureStatus getStatus() {
        return status;
    }

    public void setStatus(CandidatureStatus status) {
        this.status = status;
    }

    public LocalDateTime getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(LocalDateTime decidedAt) {
        this.decidedAt = decidedAt;
    }

    public ProfessorProfile getDecidedBy() {
        return decidedBy;
    }

    public void setDecidedBy(ProfessorProfile decidedBy) {
        this.decidedBy = decidedBy;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }
}