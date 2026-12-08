import { CommonModule } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { CandidatureResponse } from '../../models/candidature';
import { StudentProfile } from '../../models/student-profile';
import { CandidatureService } from '../../services/candidature.service';
import { InstanceConfigService } from '../../services/instance-config.service';
import { StudentProfileService } from '../../services/student-profile.service';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.css'
})
export class DashboardComponent implements OnInit {
  readonly auth = inject(AuthService);
  readonly instance = inject(InstanceConfigService);
  private readonly profileService = inject(StudentProfileService);
  private readonly candidatureService = inject(CandidatureService);

  loading = true;
  profile: StudentProfile | null = null;
  candidature: CandidatureResponse | null = null;

  get label(): string {
    return this.instance.config().label;
  }

  get academicYear(): string {
    return this.instance.config().academicYear;
  }

  ngOnInit(): void {
    this.loadOverview();
  }

  loadOverview(): void {
    this.loading = true;

    this.profileService.getMyProfile().subscribe({
      next: (profile) => {
        this.profile = profile;

        this.candidatureService.getMyCandidature().subscribe({
          next: (cand) => {
            this.candidature = cand;
            this.loading = false;
          },
          error: () => {
            this.candidature = null;
            this.loading = false;
          }
        });
      },
      error: () => {
        this.profile = null;
        this.candidature = null;
        this.loading = false;
      }
    });
  }

  get isProfileComplete(): boolean {
    return !!(
      this.profile?.firstName &&
      this.profile?.lastName &&
      this.profile?.email &&
      this.profile?.diplomaType &&
      this.profile?.documentName
    );
  }
}
