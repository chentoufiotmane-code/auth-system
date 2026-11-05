import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import {
  CandidatureRequest,
  CandidatureResponse,
  Filiere,
  FormationCandidatureRequest,
  FormationType
} from '../../models/candidature';
import { StudentProfile } from '../../models/student-profile';
import { CandidatureService } from '../../services/candidature.service';
import { StudentProfileService } from '../../services/student-profile.service';

@Component({
  selector: 'app-candidature',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './candidature.component.html',
  styleUrl: './candidature.component.css'
})
export class CandidatureComponent implements OnInit {
  private readonly candidatureService = inject(CandidatureService);
  private readonly profileService = inject(StudentProfileService);
  private readonly router = inject(Router);

  loading = true;
  submitting = false;
  cancelling = false;

  profile: StudentProfile | null = null;
  profileIncomplete = false;
  profileIncompleteReason = '';

  existingCandidature: CandidatureResponse | null = null;

  // Formation selection checkboxes
  applyInitiale = true;
  applyAmenage = false;

  // Filieres loaded from API
  filieresInitiale: Filiere[] = [];
  filieresAmenage: Filiere[] = [];

  // Chosen filiere IDs (up to 3 for each formation mode)
  // [choix1, choix2, choix3]
  selectedInitiale: (number | null)[] = [null, null, null];
  selectedAmenage: (number | null)[] = [null, null, null];

  successMessage = '';
  errorMessage = '';

  ngOnInit(): void {
    this.loadData();
  }

  loadData(): void {
    this.loading = true;
    this.errorMessage = '';
    this.successMessage = '';

    // 1. Check profile completeness
    this.profileService.getMyProfile().subscribe({
      next: (profile) => {
        this.profile = profile;

        if (!profile.firstName || !profile.lastName || !profile.email || !profile.diplomaType) {
          this.profileIncomplete = true;
          this.profileIncompleteReason = 'Veuillez renseigner toutes vos informations personnelles et votre diplôme.';
          this.loading = false;
          return;
        }

        if (!profile.documentName) {
          this.profileIncomplete = true;
          this.profileIncompleteReason = 'Veuillez téléverser votre dossier justificatif PDF dans votre profil avant de postuler.';
          this.loading = false;
          return;
        }

        // 2. Profile is valid, check if candidature already submitted
        this.checkExistingCandidature();
      },
      error: (err: HttpErrorResponse) => {
        if (err.status === 404) {
          this.profileIncomplete = true;
          this.profileIncompleteReason = 'Vous devez d\'abord créer et renseigner votre profil étudiant avant de postuler.';
        } else {
          this.errorMessage = 'Impossible de charger votre profil étudiant. Veuillez réessayer.';
        }
        this.loading = false;
      }
    });
  }

  private checkExistingCandidature(): void {
    this.candidatureService.getMyCandidature().subscribe({
      next: (candidature) => {
        this.existingCandidature = candidature;
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        if (err.status === 404 || err.status === 400) {
          // No candidature submitted yet, load available filieres for the form
          this.existingCandidature = null;
          this.loadFilieres();
        } else {
          this.errorMessage = err.error?.detail || 'Erreur lors de la vérification de vos candidatures.';
          this.loading = false;
        }
      }
    });
  }

  private loadFilieres(): void {
    this.candidatureService.getFilieresByFormation('INITIALE').subscribe({
      next: (data) => {
        this.filieresInitiale = data;
      },
      error: () => {
        this.errorMessage = 'Impossible de charger la liste des filières en formation initiale.';
      }
    });

    this.candidatureService.getFilieresByFormation('TEMPS_AMENAGE').subscribe({
      next: (data) => {
        this.filieresAmenage = data;
        this.loading = false;
      },
      error: () => {
        this.errorMessage = 'Impossible de charger la liste des filières en temps aménagé.';
        this.loading = false;
      }
    });
  }

  // Filter out already selected filieres for a slot in INITIALE
  getAvailableInitialeOptions(slotIndex: number): Filiere[] {
    const selectedOtherSlots = this.selectedInitiale
      .filter((id, idx) => idx !== slotIndex && id !== null);

    return this.filieresInitiale.filter(
      f => !selectedOtherSlots.includes(f.id)
    );
  }

  // Filter out already selected filieres for a slot in TEMPS_AMENAGE
  getAvailableAmenageOptions(slotIndex: number): Filiere[] {
    const selectedOtherSlots = this.selectedAmenage
      .filter((id, idx) => idx !== slotIndex && id !== null);

    return this.filieresAmenage.filter(
      f => !selectedOtherSlots.includes(f.id)
    );
  }

  getChosenInitialeCount(): number {
    return this.selectedInitiale.filter(id => id !== null && id !== undefined && id > 0).length;
  }

  getChosenAmenageCount(): number {
    return this.selectedAmenage.filter(id => id !== null && id !== undefined && id > 0).length;
  }

  getFiliereName(filiereId: number | null, list: Filiere[]): string {
    if (!filiereId) return '';
    return list.find(f => f.id === filiereId)?.name ?? '';
  }

  validateForm(): boolean {
    this.errorMessage = '';

    if (!this.applyInitiale && !this.applyAmenage) {
      this.errorMessage = 'Veuillez sélectionner au moins un type de formation (Formation Initiale et/ou Formation Temps Aménagé).';
      return false;
    }

    if (this.applyInitiale) {
      const count = this.getChosenInitialeCount();
      if (count === 0) {
        this.errorMessage = 'Veuillez sélectionner au moins 1 filière pour la Formation Initiale (Choix 1 obligatoire).';
        return false;
      }
      if (!this.selectedInitiale[0]) {
        this.errorMessage = 'Le Choix 1 est obligatoire pour la Formation Initiale.';
        return false;
      }
    }

    if (this.applyAmenage) {
      const count = this.getChosenAmenageCount();
      if (count === 0) {
        this.errorMessage = 'Veuillez sélectionner au moins 1 filière pour la Formation Temps Aménagé (Choix 1 obligatoire).';
        return false;
      }
      if (!this.selectedAmenage[0]) {
        this.errorMessage = 'Le Choix 1 est obligatoire pour la Formation Temps Aménagé.';
        return false;
      }
    }

    return true;
  }

  submit(): void {
    if (!this.validateForm()) {
      return;
    }

    const formations: FormationCandidatureRequest[] = [];

    if (this.applyInitiale) {
      const filiereIds = this.selectedInitiale
        .filter((id): id is number => id !== null && id !== undefined && id > 0);

      formations.push({
        formationType: 'INITIALE',
        filiereIds
      });
    }

    if (this.applyAmenage) {
      const filiereIds = this.selectedAmenage
        .filter((id): id is number => id !== null && id !== undefined && id > 0);

      formations.push({
        formationType: 'TEMPS_AMENAGE',
        filiereIds
      });
    }

    const request: CandidatureRequest = { formations };

    this.submitting = true;
    this.errorMessage = '';
    this.successMessage = '';

    this.candidatureService.submitCandidature(request).subscribe({
      next: (response) => {
        this.existingCandidature = response;
        this.successMessage = 'Votre candidature a été soumise avec succès !';
        this.submitting = false;
      },
      error: (err: HttpErrorResponse) => {
        this.submitting = false;
        if (err.error?.detail) {
          this.errorMessage = err.error.detail;
        } else if (err.status === 409) {
          this.errorMessage = 'Vous avez déjà soumis une candidature pour cette année.';
        } else if (err.status === 400) {
          this.errorMessage = 'Les informations de candidature sont invalides.';
        } else {
          this.errorMessage = 'Une erreur est survenue lors de la soumission de votre candidature.';
        }
      }
    });
  }

  cancelCandidature(): void {
    if (!confirm('Êtes-vous sûr de vouloir annuler votre candidature ? Cette action est irréversible.')) {
      return;
    }

    this.cancelling = true;
    this.errorMessage = '';
    this.successMessage = '';

    this.candidatureService.cancelMyCandidature().subscribe({
      next: () => {
        this.existingCandidature = null;
        this.cancelling = false;
        this.successMessage = 'Votre candidature a été annulée. Vous pouvez soumettre une nouvelle candidature.';
        this.loadFilieres();
      },
      error: (err: HttpErrorResponse) => {
        this.cancelling = false;
        if (err.error?.detail) {
          this.errorMessage = err.error.detail;
        } else {
          this.errorMessage = 'Impossible d\'annuler votre candidature.';
        }
      }
    });
  }

  canCancelCandidature(): boolean {
    if (!this.existingCandidature) return false;
    return this.existingCandidature.formations.every(f => f.status === 'SUBMITTED');
  }

  getStatusBadgeClass(status: string): string {
    switch (status) {
      case 'SUBMITTED':
        return 'badge-submitted';
      case 'UNDER_REVIEW':
        return 'badge-review';
      case 'ACCEPTED':
        return 'badge-accepted';
      case 'REJECTED':
        return 'badge-rejected';
      default:
        return 'badge-default';
    }
  }

  getStatusLabel(status: string): string {
    switch (status) {
      case 'SUBMITTED':
        return 'Soumise (En attente d\'examen)';
      case 'UNDER_REVIEW':
        return 'En cours d\'examen';
      case 'ACCEPTED':
        return 'Candidature Retenue / Admis';
      case 'REJECTED':
        return 'Non Retenu';
      default:
        return status;
    }
  }
}
