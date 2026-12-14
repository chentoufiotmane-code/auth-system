import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { AdminCandidature, CandidatureStatus, FiliereCandidatureStats, FormationCandidatureResponse, FormationType } from '../../models/candidature';
import { CandidatureService } from '../../services/candidature.service';
import { InstanceConfigService } from '../../services/instance-config.service';

@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './admin.component.html',
  styleUrl: './admin.component.css'
})
export class AdminComponent implements OnInit {
  private readonly candidatureService = inject(CandidatureService);
  private readonly sanitizer = inject(DomSanitizer);
  readonly instance = inject(InstanceConfigService);

  loading = true;
  updatingId: number | null = null;
  editingFormationId: number | null = null;
  errorMessage = '';
  successMessage = '';

  rejectDialogOpen = false;
  rejectTargetFormation: FormationCandidatureResponse | null = null;
  rejectReasonOption = '';
  rejectReasonDetail = '';
  rejectSubmitting = false;
  rejectError = '';

  readonly rejectReasons = [
    {
      value: 'DOSSIER_INCOMPLET',
      label: 'Dossier incomplet',
      hint: 'Pièces justificatives manquantes ou illisibles.',
    },
    {
      value: 'NOTE_INSUFFISANTE',
      label: 'Note inférieure au seuil requis',
      hint: 'Les moyennes ne permettent pas d’intégrer la formation.',
    },
    {
      value: 'DIPLOME_NON_CONCERNE',
      label: 'Diplôme non demandé',
      hint: 'Le diplôme obtenu ne correspond pas à la formation visée.',
    },
    {
      value: 'AUTRE',
      label: 'Autre motif',
      hint: 'Précisez le motif du refus ci-dessous.',
    },
  ] as const;

  candidatures: AdminCandidature[] = [];
  filiereStats: FiliereCandidatureStats[] = [];

  // Filters
  searchTerm = '';
  selectedStatusFilter = 'ALL';
  selectedFormationFilter: 'ALL' | FormationType = 'ALL';

  // PDF Preview Modal
  previewModalOpen = false;
  previewStudentName = '';
  previewPdfUrl: SafeResourceUrl | null = null;
  private currentObjectUrl: string | null = null;

  ngOnInit(): void {
    this.loadCandidatures();
  }

  loadCandidatures(): void {
    this.loading = true;
    this.errorMessage = '';

    this.candidatureService.getAllCandidatures().subscribe({
      next: (data) => {
        this.candidatures = data;
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = 'Impossible de charger les candidatures. Assurez-vous d\'avoir le rôle ADMIN.';
        this.loading = false;
      }
    });

    // Filière statistics are independent from the candidature list: a failure
    // here must not prevent the admin from reviewing applications.
    this.candidatureService.getFiliereStats().subscribe({
      next: (stats) => {
        this.filiereStats = stats;
      },
      error: () => {
        this.filiereStats = [];
      }
    });
  }

  get filteredCandidatures(): AdminCandidature[] {
    return this.candidatures.filter(c => {
      // 1. Search term filter (student name or email)
      const term = this.searchTerm.toLowerCase().trim();
      const matchesSearch = !term ||
        (c.firstName && c.firstName.toLowerCase().includes(term)) ||
        (c.lastName && c.lastName.toLowerCase().includes(term)) ||
        (c.email && c.email.toLowerCase().includes(term)) ||
        (c.diplomaName && c.diplomaName.toLowerCase().includes(term));

      // 2. Formation type filter
      const matchesFormation = this.selectedFormationFilter === 'ALL' ||
        c.formations.some(f => f.formationType === this.selectedFormationFilter);

      // 3. Status filter
      const matchesStatus = this.selectedStatusFilter === 'ALL' ||
        c.formations.some(f => f.status === this.selectedStatusFilter);

      return matchesSearch && matchesFormation && matchesStatus;
    });
  }

  // Count metrics
  get totalCandidatures(): number {
    return this.candidatures.length;
  }

  get countUnderReview(): number {
    return this.candidatures.filter(c => c.formations.some(f => f.status === 'UNDER_REVIEW')).length;
  }

  get countAccepted(): number {
    return this.candidatures.filter(c => c.formations.some(f => f.status === 'ACCEPTED')).length;
  }

  get countRejected(): number {
    return this.candidatures.filter(c => c.formations.some(f => f.status === 'REJECTED')).length;
  }

  // Largest per-filière count, used to scale the comparison bars.
  get maxFiliereCandidates(): number {
    return Math.max(1, ...this.filiereStats.map(s => s.totalCandidates));
  }

  get totalFiliereCandidates(): number {
    return this.filiereStats.reduce((sum, s) => sum + s.totalCandidates, 0);
  }

  isDecided(status: CandidatureStatus): boolean {
    return status === 'ACCEPTED' || status === 'REJECTED';
  }

  startEdit(formation: FormationCandidatureResponse): void {
    this.editingFormationId = formation.id;
    this.errorMessage = '';
    this.successMessage = '';
  }

  cancelEdit(): void {
    this.editingFormationId = null;
  }

  acceptFormation(formation: FormationCandidatureResponse): void {
    this.updateStatus(formation.id, 'ACCEPTED', null, (ok) => {
      if (ok) {
        this.editingFormationId = null;
      }
    });
  }

  openRejectDialog(formation: FormationCandidatureResponse): void {
    this.rejectTargetFormation = formation;
    this.rejectReasonOption = '';
    this.rejectReasonDetail = '';
    this.rejectError = '';
    this.errorMessage = '';
    this.successMessage = '';
    this.rejectDialogOpen = true;
  }

  cancelReject(): void {
    if (!this.rejectSubmitting) {
      this.rejectDialogOpen = false;
      this.rejectError = '';
    }
  }

  confirmReject(): void {
    const formation = this.rejectTargetFormation;

    if (!formation) {
      return;
    }

    if (!this.rejectReasonOption) {
      this.rejectError = 'Veuillez sélectionner un motif de refus.';
      return;
    }

    const detail = this.rejectReasonDetail.trim();

    if (this.rejectReasonOption === 'AUTRE' && !detail) {
      this.rejectError = 'Veuillez préciser le motif du refus.';
      return;
    }

    const selected = this.rejectReasons.find(
      (reason) => reason.value === this.rejectReasonOption
    );

    const reason = this.rejectReasonOption === 'AUTRE'
      ? detail
      : `${selected?.label ?? 'Refus'}${detail ? ` : ${detail}` : ''}`;

    this.rejectSubmitting = true;
    this.rejectError = '';

    this.updateStatus(formation.id, 'REJECTED', reason, (ok) => {
      this.rejectSubmitting = false;

      if (ok) {
        this.rejectDialogOpen = false;
        this.editingFormationId = null;
      } else {
        this.rejectError = this.errorMessage;
        this.errorMessage = '';
      }
    });
  }

  updateStatus(
    formationId: number,
    status: CandidatureStatus,
    rejectionReason: string | null = null,
    onDone?: (ok: boolean) => void
  ): void {
    this.updatingId = formationId;
    this.errorMessage = '';
    this.successMessage = '';

    this.candidatureService
      .updateFormationStatus(formationId, status, rejectionReason)
      .subscribe({
        next: (updatedFormation) => {
          // Update local state
          for (const c of this.candidatures) {
            const form = c.formations.find(f => f.id === formationId);
            if (form) {
              form.status = updatedFormation.status;
              form.choix = updatedFormation.choix;
              break;
            }
          }
          this.updatingId = null;
          this.successMessage = status === 'REJECTED'
            ? 'Candidature refusée. Le motif est maintenant visible par l\'étudiant.'
            : 'Candidature acceptée avec succès.';
          onDone?.(true);
        },
        error: (err: HttpErrorResponse) => {
          this.updatingId = null;
          const detail = err.error?.detail ?? err.error?.message;
          this.errorMessage = typeof detail === 'string' && detail.trim()
            ? detail
            : 'Échec de la mise à jour du statut.';
          onDone?.(false);
        }
      });
  }

  openDocument(studentProfileId: number, studentName: string): void {
    this.previewStudentName = studentName;
    this.previewModalOpen = true;

    this.candidatureService.getAdminStudentDocument(studentProfileId).subscribe({
      next: (blob) => {
        if (this.currentObjectUrl) {
          URL.revokeObjectURL(this.currentObjectUrl);
        }
        this.currentObjectUrl = URL.createObjectURL(blob);
        this.previewPdfUrl = this.sanitizer.bypassSecurityTrustResourceUrl(this.currentObjectUrl);
      },
      error: () => {
        this.errorMessage = 'Impossible de charger le dossier PDF pour cet étudiant.';
        this.closePreview();
      }
    });
  }

  closePreview(): void {
    this.previewModalOpen = false;
    if (this.currentObjectUrl) {
      URL.revokeObjectURL(this.currentObjectUrl);
      this.currentObjectUrl = null;
    }
    this.previewPdfUrl = null;
  }

  getStatusBadgeClass(status: string): string {
    switch (status) {
      case 'UNDER_REVIEW': return 'badge-review';
      case 'ACCEPTED': return 'badge-accepted';
      case 'REJECTED': return 'badge-rejected';
      default: return 'badge-default';
    }
  }

  getStatusLabel(status: string): string {
    switch (status) {
      case 'UNDER_REVIEW': return 'En examen';
      case 'ACCEPTED': return 'Admis / Retenu';
      case 'REJECTED': return 'Refusé';
      default: return status;
    }
  }

  getFormationLabel(formationType: FormationType): string {
    switch (formationType) {
      case 'INITIALE': return 'Formation Initiale';
      case 'TEMPS_AMENAGE': return 'Formation Temps Aménagé';
      default: return formationType;
    }
  }
}
