import { CommonModule } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AdminCandidature, CandidatureStatus, FiliereCandidatureStats } from '../../../models/candidature';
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

  get countUnderReview(): number {
    return this.candidatures.filter(c => c.formations.some(f => f.status === 'UNDER_REVIEW')).length;
  }

  get countAccepted(): number {
    return this.candidatures.filter(c => c.formations.some(f => f.status === 'ACCEPTED')).length;
  }

  get countRejected(): number {
    return this.candidatures.filter(c => c.formations.some(f => f.status === 'REJECTED')).length;
  }

  get maxFiliereCandidates(): number {
    return Math.max(1, ...this.filiereStats.map(s => s.totalCandidates));
  }

  get totalFiliereCandidates(): number {
    return this.filiereStats.reduce((sum, s) => sum + s.totalCandidates, 0);
  }
}
