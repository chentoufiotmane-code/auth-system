import { CommonModule } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AdminCandidature, FiliereCandidatureStats } from '../../../models/candidature';
import { CandidatureService } from '../../../services/candidature.service';
import { InstanceConfigService } from '../../../services/instance-config.service';

@Component({
  selector: 'app-admin-stats',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './admin-stats.component.html',
  styleUrl: './admin-stats.component.css'
})
export class AdminStatsComponent implements OnInit {
  private readonly candidatureService = inject(CandidatureService);
  readonly instance = inject(InstanceConfigService);

  loading = true;
  errorMessage = '';
  exportingFiliereId: number | null = null;
  exportingBundleFiliereId: number | null = null;

  candidatures: AdminCandidature[] = [];
  filiereStats: FiliereCandidatureStats[] = [];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.errorMessage = '';

    this.candidatureService.getAllCandidatures().subscribe({
      next: (data) => {
        this.candidatures = data;
        this.loading = false;
      },
      error: () => {
        this.errorMessage = 'Impossible de charger les statistiques. Assurez-vous d\'avoir le rôle ADMIN.';
        this.loading = false;
      }
    });

    this.candidatureService.getFiliereStats().subscribe({
      next: (stats) => {
        this.filiereStats = stats;
      },
      error: () => {
        this.filiereStats = [];
      }
    });
  }

  get totalCandidatures(): number {
    return this.candidatures.length;
  }

  get maxFiliereCandidates(): number {
    return Math.max(1, ...this.filiereStats.map(s => s.totalCandidates));
  }

  get totalFiliereCandidates(): number {
    return this.filiereStats.reduce((sum, s) => sum + s.totalCandidates, 0);
  }

  /** Download the Excel list of candidates for one filière. */
  downloadFiliereCandidates(stat: FiliereCandidatureStats): void {
    this.exportingFiliereId = stat.filiereId;
    this.errorMessage = '';

    this.candidatureService.exportFiliereCandidates(stat.filiereId).subscribe({
      next: (blob) => {
        const safeName = stat.filiereName.replace(/[^\p{L}\p{N}_-]+/gu, '_');
        this.saveBlob(
          blob,
          `candidats-${safeName}-${this.instance.config().academicYear}.xlsx`
        );
        this.exportingFiliereId = null;
      },
      error: () => {
        this.exportingFiliereId = null;
        this.errorMessage = 'Impossible de télécharger la liste de cette filière.';
      }
    });
  }

  /** Download the Excel list AND all uploaded PDF dossiers for one filière. */
  downloadFiliereBundle(stat: FiliereCandidatureStats): void {
    this.exportingBundleFiliereId = stat.filiereId;
    this.errorMessage = '';

    this.candidatureService.exportFiliereBundle(stat.filiereId).subscribe({
      next: (blob) => {
        const safeName = stat.filiereName.replace(/[^\p{L}\p{N}_-]+/gu, '_');
        this.saveBlob(
          blob,
          `candidats-${safeName}-${this.instance.config().academicYear}-avec-dossiers.zip`
        );
        this.exportingBundleFiliereId = null;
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
}
