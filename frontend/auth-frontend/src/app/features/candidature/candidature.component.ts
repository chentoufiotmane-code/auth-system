import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { CandidatureRequest, CandidatureResponse, Filiere } from '../../models/candidature';
import { StudentProfile } from '../../models/student-profile';
import { CandidatureService } from '../../services/candidature.service';
import { InstanceConfigService } from '../../services/instance-config.service';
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
  readonly instance = inject(InstanceConfigService);

  loading = true;
  submitting = false;
  cancelling = false;
  downloading = false;
  showConfirmDialog = false;

  profile: StudentProfile | null = null;
  profileIncomplete = false;
  profileIncompleteReason = '';

  existingCandidature: CandidatureResponse | null = null;

  // Filières are already scoped to this instance's formation type.
  filieres: Filiere[] = [];

  // Chosen filière IDs by preference: [choix1, choix2, choix3]
  selected: (number | null)[] = [null, null, null];

  successMessage = '';
  errorMessage = '';

  get label(): string {
    return this.instance.config().label;
  }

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

        if (!profile.firstName || !profile.lastName || !profile.email || !profile.cinOrPassport || !profile.diplomaType) {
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

        // 2. Profile is valid, check if a candidature already exists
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
          // No candidature submitted yet, load available filières for the form
          this.existingCandidature = null;
          this.loadFilieres();
        } else {
          this.errorMessage = err.error?.detail || 'Erreur lors de la vérification de votre candidature.';
          this.loading = false;
        }
      }
    });
  }

  private loadFilieres(): void {
    this.candidatureService.getActiveFilieres().subscribe({
      next: (data) => {
        this.filieres = data;
        this.loading = false;
      },
      error: () => {
        this.errorMessage = `Impossible de charger la liste des filières en ${this.label}.`;
        this.loading = false;
      }
    });
  }

  // Filter out already selected filieres for a slot
  getAvailableOptions(slotIndex: number): Filiere[] {
    const selectedOtherSlots = this.selected
      .filter((id, idx) => idx !== slotIndex && id !== null);

    return this.filieres.filter(
      f => !selectedOtherSlots.includes(f.id)
    );
  }

  getChosenCount(): number {
    return this.selected.filter(id => id !== null && id !== undefined && id > 0).length;
  }

  getSelectedFiliere(slotIndex: number): Filiere | undefined {
    const id = this.selected[slotIndex];
    if (!id) {
      return undefined;
    }
    return this.filieres.find(f => f.id === id);
  }

  validateForm(): boolean {
    this.errorMessage = '';

    if (!this.selected[0]) {
      this.errorMessage = `Le Choix 1 est obligatoire pour la ${this.label}.`;
      return false;
    }

    return true;
  }

  submit(): void {
    if (!this.validateForm()) {
      return;
    }

    // Open the in-app confirmation dialog instead of the browser default one.
    this.showConfirmDialog = true;
  }

  getSelectedFilieres(): Filiere[] {
    return this.selected
      .filter((id): id is number => id !== null && id !== undefined && id > 0)
      .map(id => this.filieres.find(f => f.id === id))
      .filter((f): f is Filiere => f !== undefined);
  }

  cancelConfirm(): void {
    if (this.submitting) {
      return;
    }
    this.showConfirmDialog = false;
  }

  confirmSubmit(): void {
    this.showConfirmDialog = false;

    const filiereIds = this.selected
      .filter((id): id is number => id !== null && id !== undefined && id > 0);

    const request: CandidatureRequest = { filiereIds };

    this.submitting = true;
    this.errorMessage = '';
    this.successMessage = '';

    this.candidatureService.submitCandidature(request).subscribe({
      next: (response) => {
        this.existingCandidature = response;
        this.successMessage = 'Votre candidature a été confirmée avec succès ! Vous pouvez télécharger votre récépissé.';
        this.submitting = false;
      },
      error: (err: HttpErrorResponse) => {
        this.submitting = false;
        if (err.error?.detail) {
          this.errorMessage = err.error.detail;
        } else if (err.status === 409) {
          this.errorMessage = `Vous avez déjà soumis une candidature en ${this.label} pour cette année.`;
        } else if (err.status === 400) {
          this.errorMessage = 'Les informations de candidature sont invalides.';
        } else {
          this.errorMessage = 'Une erreur est survenue lors de la confirmation de votre candidature.';
        }
      }
    });
  }

  downloadReceipt(): void {
    if (!this.existingCandidature) {
      return;
    }

    this.downloading = true;
    this.errorMessage = '';

    this.candidatureService.downloadReceipt().subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = `recepisse-candidature-${this.existingCandidature?.id ?? ''}.pdf`;
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        URL.revokeObjectURL(url);
        this.downloading = false;
      },
      error: () => {
        this.downloading = false;
        this.errorMessage = 'Impossible de télécharger votre récépissé. Veuillez réessayer.';
      }
    });
  }

  isFinalized(): boolean {
    if (!this.existingCandidature) {
      return false;
    }
    // Candidatures created before the confirmation feature are treated as
    // locked (finalized === null/undefined) so the receipt stays available.
    return this.existingCandidature.finalized !== false;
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
        this.selected = [null, null, null];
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
    // Once a candidature is confirmed, the choices are final and locked.
    return false;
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
