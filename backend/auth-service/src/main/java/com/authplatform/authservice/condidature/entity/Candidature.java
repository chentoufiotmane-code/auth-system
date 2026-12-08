package com.authplatform.authservice.condidature.entity;


import com.authplatform.authservice.student.StudentProfile;
import jakarta.persistence.*;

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
    @Column(
            name = "formation_type",
            nullable = false,
            columnDefinition = "varchar(20) default 'INITIALE'"
    )
    private FormationType formationType;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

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

    public List<FormationCandidature> getFormations() {
        return formations;
    }
}
