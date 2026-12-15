import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import {
  AdminCandidature,
  CandidatureChoixResponse,
  CandidatureStatus,
  FormationCandidatureResponse,
  FormationType,
} from '../../models/candidature';
import { ProfessorFiliere } from '../../models/professor';
import { ProfessorService } from '../../services/professor.service';

@Component({
  selector: 'app-professor-candidatures',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './professor.component.html',
  styleUrl: './professor.component.css',
})
export class ProfessorComponent implements OnInit {
  private readonly professorService = inject(ProfessorService);
  private readonly sanitizer = inject(DomSanitizer);

  loading = true;
  updatingChoixId: number | null = null;
  editingChoixId: number | null = null;
  errorMessage = '';
  successMessage = '';

  rejectDialogOpen = false;
  rejectTargetFormation: FormationCandidatureResponse | null = null;
  rejectTargetChoix: CandidatureChoixResponse | null = null;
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

  myFilieres: ProfessorFiliere[] = [];
  private myFiliereIds = new Set<number>();
  candidatures: AdminCandidature[] = [];

  // Filters
  searchTerm = '';
  selectedStatusFilter = 'ALL';
  selectedFiliereFilter = 'ALL';

  // Pagination
  pageSize = 10;
  currentPage = 1;
  readonly pageSizes = [5, 10, 20];

  // PDF preview
  previewModalOpen = false;
  previewStudentName = '';
  previewPdfUrl: SafeResourceUrl | null = null;
  private currentObjectUrl: string | null = null;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.errorMessage = '';

    this.professorService.getMyFilieres().subscribe({
      next: (filieres) => {
        this.myFilieres = filieres;
        this.myFiliereIds = new Set(filieres.map((f) => f.id));
        this.loadCandidatures();
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = this.readError(
          err,
          'Impossible de charger vos filières. Assurez-vous d\'avoir le rôle PROFESSEUR.'
        );
        this.loading = false;
      },
    });
  }

  private loadCandidatures(): void {
    this.professorService.getMyCandidatures().subscribe({
      next: (candidatures) => {
        this.candidatures = candidatures;
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = this.readError(
          err,
          'Impossible de charger les candidatures.'
        );
        this.loading = false;
      },
    });
  }

  get filteredCandidatures(): AdminCandidature[] {
    const term = this.searchTerm.toLowerCase().trim();

    return this.candidatures.filter((candidature) => {
      const matchesSearch =
        !term ||
        candidature.firstName?.toLowerCase().includes(term) ||
        candidature.lastName?.toLowerCase().includes(term) ||
        candidature.email?.toLowerCase().includes(term) ||
        candidature.formations.some((formation) =>
          formation.choix.some((choix) =>
            choix.filiereName.toLowerCase().includes(term)
          )
        );

      const matchesFiliere =
        this.selectedFiliereFilter === 'ALL' ||
        candidature.formations.some((formation) =>
          formation.choix.some(
            (choix) =>
              String(choix.filiereId) === this.selectedFiliereFilter
          )
        );

      const matchesStatus =
        this.selectedStatusFilter === 'ALL' ||
        candidature.formations.some((formation) =>
          formation.choix.some(
            (choix) =>
              this.isMine(choix) &&
              choix.status === this.selectedStatusFilter
          )
        );

      return matchesSearch && matchesFiliere && matchesStatus;
    });
  }

  get totalFiltered(): number {
    return this.filteredCandidatures.length;
  }

  get totalPages(): number {
    return Math.max(1, Math.ceil(this.totalFiltered / this.pageSize));
  }

  get safePage(): number {
    return Math.min(this.currentPage, this.totalPages);
  }

  get paginatedCandidatures(): AdminCandidature[] {
    const start = (this.safePage - 1) * this.pageSize;
    return this.filteredCandidatures.slice(start, start + this.pageSize);
  }

  get pageStart(): number {
    return this.totalFiltered === 0 ? 0 : (this.safePage - 1) * this.pageSize + 1;
  }

  get pageEnd(): number {
    return Math.min(this.safePage * this.pageSize, this.totalFiltered);
  }

  onFiltersChanged(): void {
    this.currentPage = 1;
  }

  onPageSizeChanged(): void {
    this.currentPage = 1;
  }

  goToPage(page: number): void {
    this.currentPage = Math.min(Math.max(1, page), this.totalPages);
  }

  get countPending(): number {
    return this.countMineByStatus('UNDER_REVIEW');
  }

  get countDecided(): number {
    return (
      this.countMineByStatus('ACCEPTED') +
      this.countMineByStatus('REJECTED')
    );
  }

  private countMineByStatus(status: CandidatureStatus): number {
    let count = 0;
    for (const candidature of this.candidatures) {
      for (const formation of candidature.formations) {
        count += formation.choix.filter(
          (choix) => this.isMine(choix) && choix.status === status
        ).length;
      }
    }
    return count;
  }

  get allChoix(): CandidatureChoixResponse[] {
    return this.candidatures
      .flatMap((c) => c.formations)
      .flatMap((f) => f.choix);
  }

  isMine(choix: CandidatureChoixResponse): boolean {
    return this.myFiliereIds.has(choix.filiereId);
  }

  isDecided(status: CandidatureStatus): boolean {
    return status === 'ACCEPTED' || status === 'REJECTED';
  }

  startEdit(choix: CandidatureChoixResponse): void {
    this.editingChoixId = choix.id;
    this.errorMessage = '';
    this.successMessage = '';
  }

  cancelEdit(): void {
    this.editingChoixId = null;
  }

  acceptChoice(
    formation: FormationCandidatureResponse,
    choix: CandidatureChoixResponse
  ): void {
    this.updateChoiceStatus(formation, choix, 'ACCEPTED', null, (ok) => {
      if (ok) {
        this.editingChoixId = null;
      }
    });
  }

  openRejectDialog(
    formation: FormationCandidatureResponse,
    choix: CandidatureChoixResponse
  ): void {
    this.rejectTargetFormation = formation;
    this.rejectTargetChoix = choix;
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
    const choix = this.rejectTargetChoix;

    if (!formation || !choix) {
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

    this.updateChoiceStatus(formation, choix, 'REJECTED', reason, (ok) => {
      this.rejectSubmitting = false;

      if (ok) {
        this.rejectDialogOpen = false;
        this.editingChoixId = null;
      } else {
        this.rejectError = this.errorMessage;
        this.errorMessage = '';
      }
    });
  }

  updateChoiceStatus(
    formation: FormationCandidatureResponse,
    choix: CandidatureChoixResponse,
    status: CandidatureStatus,
    rejectionReason: string | null = null,
    onDone?: (ok: boolean) => void
  ): void {
    this.updatingChoixId = choix.id;
    this.errorMessage = '';
    this.successMessage = '';

    this.professorService
      .updateChoiceStatus(choix.id, status, rejectionReason)
      .subscribe({
        next: (updated) => {
          choix.status = updated.status;
          choix.decidedAt = updated.decidedAt;
          choix.rejectionReason = updated.rejectionReason;
          formation.status = this.deriveStatus(formation);
          this.updatingChoixId = null;
          this.successMessage = `Décision enregistrée pour ${updated.filiereName}.`;
          onDone?.(true);
        },
        error: (err: HttpErrorResponse) => {
          this.updatingChoixId = null;
          this.errorMessage = this.readError(
            err,
            'Échec de l\'enregistrement de la décision.'
          );
          onDone?.(false);
        },
      });
  }

  openDocument(studentProfileId: number, studentName: string): void {
    this.previewStudentName = studentName;
    this.previewModalOpen = true;

    this.professorService.getStudentDocument(studentProfileId).subscribe({
      next: (blob) => {
        if (this.currentObjectUrl) {
          URL.revokeObjectURL(this.currentObjectUrl);
        }
        this.currentObjectUrl = URL.createObjectURL(blob);
        this.previewPdfUrl =
          this.sanitizer.bypassSecurityTrustResourceUrl(this.currentObjectUrl);
      },
      error: () => {
        this.errorMessage =
          'Impossible de charger le dossier PDF pour cet étudiant.';
        this.closePreview();
      },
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
      case 'UNDER_REVIEW':
        return 'En examen';
      case 'ACCEPTED':
        return 'Admis / Retenu';
      case 'REJECTED':
        return 'Refusé';
      default:
        return status;
    }
  }

  getFormationLabel(formationType: FormationType): string {
    return formationType === 'INITIALE'
      ? 'Formation Initiale'
      : 'Formation Temps Aménagé';
  }

  private deriveStatus(
    formation: FormationCandidatureResponse
  ): CandidatureStatus {
    const statuses = formation.choix.map((c) => c.status);

    if (statuses.includes('ACCEPTED')) {
      return 'ACCEPTED';
    }
    if (statuses.includes('UNDER_REVIEW')) {
      return 'UNDER_REVIEW';
    }
    if (statuses.length > 0 && statuses.every((s) => s === 'REJECTED')) {
      return 'REJECTED';
    }
    return 'UNDER_REVIEW';
  }

  private readError(err: HttpErrorResponse, fallback: string): string {
    const detail = err.error?.detail ?? err.error?.message;
    return typeof detail === 'string' && detail.trim() ? detail : fallback;
  }
}
