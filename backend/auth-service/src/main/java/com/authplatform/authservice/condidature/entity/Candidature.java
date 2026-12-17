package com.authplatform.authservice.condidature.entity;


import com.authplatform.authservice.student.StudentProfile;
import jakarta.persistence.*;
import org.hibernate.annotations.ColumnDefault;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "candidatures",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_candidature_student_year_type",
                columnNames = {"student_profile_id", "academic_year", "formation_type"}
        )
)
public class Candidature {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(name = "academic_year", nullable = false)
    private String academicYear;

    @Enumerated(EnumType.STRING)
    @Column(name = "formation_type", nullable = false, length = 20)
    @ColumnDefault("'INITIALE'")
    private FormationType formationType;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Whether the candidate has confirmed the choices.
     *
     * <p>Nullable on purpose: rows created before this column existed have a
     * {@code null} value. They are treated as confirmed (their choices can no
     * longer be edited) so the receipt stays available for them.</p>
     */
    @Column(name = "finalized")
    private Boolean finalized = false;

    @Column(name = "confirmed_at")
    private LocalDateTime confirmedAt;

    /** Proof that the candidate accepted the legal notice when submitting. */
    @Column(name = "legal_notice_accepted", nullable = false)
    @ColumnDefault("false")
    private boolean legalNoticeAccepted = false;

    /** Server-side timestamp of the legal notice acceptance. */
    @Column(name = "legal_notice_accepted_at")
    private LocalDateTime legalNoticeAcceptedAt;

    @OneToMany(
            mappedBy = "candidature",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<FormationCandidature> formations = new ArrayList<>();

    public Candidature() {
    }

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
    }

    public void addFormation(FormationCandidature formation) {
        formations.add(formation);
        formation.setCandidature(this);
    }

    // Getters and setters

    public Long getId() {
        return id;
    }

    public StudentProfile getStudentProfile() {
        return studentProfile;
    }

    public void setStudentProfile(StudentProfile studentProfile) {
        this.studentProfile = studentProfile;
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(String academicYear) {
        this.academicYear = academicYear;
    }

    public FormationType getFormationType() {
        return formationType;
    }

    public void setFormationType(FormationType formationType) {
        this.formationType = formationType;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Boolean getFinalized() {
        return finalized;
    }

    public void setFinalized(Boolean finalized) {
        this.finalized = finalized;
    }

    public LocalDateTime getConfirmedAt() {
        return confirmedAt;
    }

    public void setConfirmedAt(LocalDateTime confirmedAt) {
        this.confirmedAt = confirmedAt;
    }

    public boolean isLegalNoticeAccepted() {
        return legalNoticeAccepted;
    }

    public void setLegalNoticeAccepted(boolean legalNoticeAccepted) {
        this.legalNoticeAccepted = legalNoticeAccepted;
    }

    public LocalDateTime getLegalNoticeAcceptedAt() {
        return legalNoticeAcceptedAt;
    }

    public void setLegalNoticeAcceptedAt(LocalDateTime legalNoticeAcceptedAt) {
        this.legalNoticeAcceptedAt = legalNoticeAcceptedAt;
    }

    public List<FormationCandidature> getFormations() {
        return formations;
    }
}
