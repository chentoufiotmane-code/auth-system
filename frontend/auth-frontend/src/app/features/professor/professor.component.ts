import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import {
  AdminCandidature,
  CandidatureChoixResponse,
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
  errorMessage = '';
  successMessage = '';
  exportingFiliereId: number | null = null;
  exportingBundleFiliereId: number | null = null;

  myFilieres: ProfessorFiliere[] = [];
  private myFiliereIds = new Set<number>();
  candidatures: AdminCandidature[] = [];

  // Filters
  searchTerm = '';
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

      return matchesSearch && matchesFiliere;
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

  get totalVoeux(): number {
    return this.allChoix.filter((choix) => this.isMine(choix)).length;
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

  get allChoix(): CandidatureChoixResponse[] {
    return this.candidatures
      .flatMap((c) => c.formations)
      .flatMap((f) => f.choix);
  }

  isMine(choix: CandidatureChoixResponse): boolean {
    return this.myFiliereIds.has(choix.filiereId);
  }

  /** Download the Excel list of candidates for one assigned filière. */
  downloadFiliereCandidates(filiere: ProfessorFiliere): void {
    this.exportingFiliereId = filiere.id;
    this.errorMessage = '';
    this.successMessage = '';

    this.professorService.exportFiliereCandidates(filiere.id).subscribe({
      next: (blob) => {
        const safeName = filiere.name.replace(/[^\p{L}\p{N}_-]+/gu, '_');
        const year = this.candidatures[0]?.academicYear ?? '';
        this.saveBlob(blob, `candidats-${safeName}-${year}.xlsx`);
        this.exportingFiliereId = null;
        this.successMessage = `Liste des candidats de ${filiere.name} téléchargée.`;
      },
      error: (err: HttpErrorResponse) => {
        this.exportingFiliereId = null;
        this.errorMessage = this.readError(
          err,
          'Impossible de télécharger la liste de cette filière.'
        );
      },
    });
  }

  /** Download the Excel list AND all uploaded PDF dossiers for one filière. */
  downloadFiliereBundle(filiere: ProfessorFiliere): void {
    this.exportingBundleFiliereId = filiere.id;
    this.errorMessage = '';
    this.successMessage = '';

    this.professorService.exportFiliereBundle(filiere.id).subscribe({
      next: (blob) => {
        const safeName = filiere.name.replace(/[^\p{L}\p{N}_-]+/gu, '_');
        const year = this.candidatures[0]?.academicYear ?? '';
        this.saveBlob(blob, `candidats-${safeName}-${year}-avec-dossiers.zip`);
        this.exportingBundleFiliereId = null;
        this.successMessage =
          `Liste et dossiers PDF de ${filiere.name} téléchargés.`;
      },
      error: (err: HttpErrorResponse) => {
        this.exportingBundleFiliereId = null;
        this.errorMessage = this.readError(
          err,
          'Impossible de télécharger la liste et les dossiers de cette filière.'
        );
      },
    });
  }

  private saveBlob(blob: Blob, fileName: string): void {
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = fileName;
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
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

  getFormationLabel(formationType: FormationType): string {
    return formationType === 'INITIALE'
      ? 'Formation Initiale'
      : 'Formation Temps Aménagé';
  }

  private readError(err: HttpErrorResponse, fallback: string): string {
    const detail = err.error?.detail ?? err.error?.message;
    return typeof detail === 'string' && detail.trim() ? detail : fallback;
  }
}
