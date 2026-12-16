import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { RouterLink } from '@angular/router';
import { AdminCandidature, FormationType } from '../../models/candidature';
import { CandidatureService } from '../../services/candidature.service';
import { InstanceConfigService } from '../../services/instance-config.service';

@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './admin.component.html',
  styleUrl: './admin.component.css'
})
export class AdminComponent implements OnInit {
  private readonly candidatureService = inject(CandidatureService);
  private readonly sanitizer = inject(DomSanitizer);
  readonly instance = inject(InstanceConfigService);

  loading = true;
  errorMessage = '';
  successMessage = '';
  exportingFiliereId: number | null = null;
  exportingBundleFiliereId: number | null = null;

  candidatures: AdminCandidature[] = [];

  // Filters
  searchTerm = '';

  // Pagination
  pageSize = 10;
  currentPage = 1;
  readonly pageSizes = [5, 10, 20];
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
  }

  /** Distinct filières with at least one candidature, for Excel downloads. */
  get filieresWithCandidatures(): { id: number; name: string }[] {
    const byId = new Map<number, string>();
    for (const candidature of this.candidatures) {
      for (const formation of candidature.formations) {
        for (const choix of formation.choix) {
          byId.set(choix.filiereId, choix.filiereName);
        }
      }
    }
    return [...byId.entries()]
      .map(([id, name]) => ({ id, name }))
      .sort((a, b) => a.name.localeCompare(b.name, 'fr'));
  }

  get filteredCandidatures(): AdminCandidature[] {
    return this.candidatures.filter(c => {
      const term = this.searchTerm.toLowerCase().trim();
      const matchesSearch = !term ||
        (c.firstName && c.firstName.toLowerCase().includes(term)) ||
        (c.lastName && c.lastName.toLowerCase().includes(term)) ||
        (c.email && c.email.toLowerCase().includes(term)) ||
        (c.diplomaName && c.diplomaName.toLowerCase().includes(term));

      const matchesFormation = this.selectedFormationFilter === 'ALL' ||
        c.formations.some(f => f.formationType === this.selectedFormationFilter);

      return matchesSearch && matchesFormation;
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

  /** Download the Excel list of candidates for one filière. */
  downloadFiliereCandidates(filiereId: number, filiereName: string): void {
    this.exportingFiliereId = filiereId;
    this.errorMessage = '';
    this.successMessage = '';

    this.candidatureService.exportFiliereCandidates(filiereId).subscribe({
      next: (blob) => {
        const safeName = filiereName.replace(/[^\p{L}\p{N}_-]+/gu, '_');
        this.saveBlob(
          blob,
          `candidats-${safeName}-${this.instance.config().academicYear}.xlsx`
        );
        this.exportingFiliereId = null;
        this.successMessage = `Liste des candidats de ${filiereName} téléchargée.`;
      },
      error: () => {
        this.exportingFiliereId = null;
        this.errorMessage = 'Impossible de télécharger la liste de cette filière.';
      }
    });
  }

  /** Download the Excel list AND all uploaded PDF dossiers for one filière. */
  downloadFiliereBundle(filiereId: number, filiereName: string): void {
    this.exportingBundleFiliereId = filiereId;
    this.errorMessage = '';
    this.successMessage = '';

    this.candidatureService.exportFiliereBundle(filiereId).subscribe({
      next: (blob) => {
        const safeName = filiereName.replace(/[^\p{L}\p{N}_-]+/gu, '_');
        this.saveBlob(
          blob,
          `candidats-${safeName}-${this.instance.config().academicYear}-avec-dossiers.zip`
        );
        this.exportingBundleFiliereId = null;
        this.successMessage =
          `Liste et dossiers PDF de ${filiereName} téléchargés.`;
      },
      error: () => {
        this.exportingBundleFiliereId = null;
        this.errorMessage =
          'Impossible de télécharger la liste et les dossiers de cette filière.';
      }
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

  getFormationLabel(formationType: FormationType): string {
    switch (formationType) {
      case 'INITIALE': return 'Formation Initiale';
      case 'TEMPS_AMENAGE': return 'Formation Temps Aménagé';
      default: return formationType;
    }
  }
}
