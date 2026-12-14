import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnDestroy, OnInit } from '@angular/core';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';

import { StudentProfile } from '../../models/student-profile';
import { StudentProfileService } from '../../services/student-profile.service';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.css'
})
export class ProfileComponent implements OnInit, OnDestroy {
  private readonly sanitizer = inject(DomSanitizer);
  private readonly fb = inject(FormBuilder);
  private readonly profileService = inject(StudentProfileService);
  private readonly router = inject(Router);

  readonly maxFileSize = 2 * 1024 * 1024;
  readonly totalSteps = 4;

  currentStep = 1;

  readonly steps = [
    { number: 1, label: 'Personal' },
    { number: 2, label: 'Academic' },
    { number: 3, label: 'Document' },
    { number: 4, label: 'Review' }
  ];

  readonly personalControls = [
    'firstName',
    'lastName',
    'email',
    'phone',
    'cinOrPassport',
    'dateOfBirth',
    'address'
  ] as const;

  readonly academicControls = [
    'diplomaType',
    'diplomaName',
    'institution',
    'graduationYear',
    'firstYearGrade',
    'secondYearGrade'
  ] as const;

  readonly diplomaTypes = [
    { value: 'BTS', label: 'BTS' },
    { value: 'DUT', label: 'DUT' },
    { value: 'DEUG', label: 'DEUG' },
    { value: 'DUST', label: 'DUST' },
    { value: 'OFPPT', label: 'OFPPT' },
    { value: 'OTHER', label: 'Other diploma' }
  ] as const;

  readonly profileForm = this.fb.group({
    firstName: ['', [Validators.required, Validators.maxLength(100)]],
    lastName: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [
      Validators.required,
      Validators.email,
      Validators.maxLength(150)
    ]],
    phone: ['', Validators.maxLength(30)],
    cinOrPassport: ['', [Validators.required, Validators.maxLength(50)]],
    dateOfBirth: [''],
    address: ['', Validators.maxLength(300)],

    diplomaType: ['', Validators.required],
    diplomaName: ['', Validators.maxLength(150)],
    institution: ['', Validators.maxLength(200)],

    graduationYear: this.fb.control<number | null>(null, [
      Validators.min(1950),
      Validators.max(2100)
    ]),
    firstYearGrade: this.fb.control<number | null>(null, [
      Validators.min(0),
      Validators.max(20)
    ]),
    secondYearGrade: this.fb.control<number | null>(null, [
      Validators.min(0),
      Validators.max(20)
    ])
  });

  loading = true;
  saving = false;
  uploading = false;
  profileExists = false;

  profileFinalized = false;
  confirmedAt: string | null = null;
  showFinalizeDialog = false;
  finalizing = false;

  documentExists = false;
  documentName: string | null = null;
  documentPreviewUrl: SafeResourceUrl | null = null;
  selectedFile: File | null = null;

  successMessage = '';
  errorMessage = '';
  documentMessage = '';

  private documentObjectUrl: string | null = null;

  ngOnInit(): void {
    this.loadProfile();
  }

  ngOnDestroy(): void {
    this.clearDocumentPreview();
  }

  get diplomaTypeLabel(): string {
    const value = this.profileForm.controls.diplomaType.value;
    return this.diplomaTypes.find(item => item.value === value)?.label ?? 'Not provided';
  }

  loadProfile(): void {
    this.loading = true;
    this.errorMessage = '';

    this.profileService.getMyProfile().subscribe({
      next: profile => {
        this.profileExists = true;
        this.profileFinalized = profile.finalized === true;
        this.confirmedAt = profile.confirmedAt ?? null;
        this.documentExists = !!profile.documentName;
        this.documentName = profile.documentName ?? null;

        this.profileForm.patchValue({
          ...profile,
          dateOfBirth: profile.dateOfBirth ?? '',
          graduationYear: profile.graduationYear ?? null,
          firstYearGrade: profile.firstYearGrade ?? null,
          secondYearGrade: profile.secondYearGrade ?? null
        });

        if (this.profileFinalized) {
          this.profileForm.disable();
          this.currentStep = 4;
        }

        this.loading = false;

        if (this.documentExists) {
          this.previewDocument();
        }
      },
      error: (error: HttpErrorResponse) => {
        if (error.status === 404) {
          this.profileExists = false;
        } else {
          this.errorMessage = 'Unable to load your profile.';
        }

        this.loading = false;
      }
    });
  }

  nextStep(): void {
    this.successMessage = '';
    this.errorMessage = '';

    if (this.currentStep === 1) {
      if (!this.validateControls(this.personalControls)) {
        return;
      }

      this.currentStep = 2;
      return;
    }

    if (this.currentStep === 2) {
      if (!this.validateControls(this.academicControls)) {
        return;
      }

      // Save the profile before enabling document upload.
      this.saveProfile(() => {
        this.currentStep = 3;
      });
      return;
    }

    if (this.currentStep === 3) {
      if (!this.documentExists) {
        this.documentMessage = 'Please upload your supporting PDF before continuing.';
        return;
      }

      this.currentStep = 4;
    }
  }

  previousStep(): void {
    if (this.currentStep > 1 && !this.saving && !this.uploading) {
      this.currentStep--;
      this.successMessage = '';
      this.errorMessage = '';
    }
  }

  goToStep(step: number): void {
    if (step < 1 || step > this.steps.length) {
      return;
    }

    this.currentStep = step;
  }

  private validateControls(
    controls: readonly (keyof typeof this.profileForm.controls)[]
  ): boolean {
    let valid = true;

    for (const name of controls) {
      const control = this.profileForm.controls[name];
      control.markAsTouched();

      if (control.invalid) {
        valid = false;
      }
    }

    return valid;
  }

  saveProfile(onSuccess?: () => void): void {
    this.successMessage = '';
    this.errorMessage = '';

    if (this.profileFinalized) {
      this.errorMessage =
        'Votre profil a déjà été confirmé et ne peut plus être modifié.';
      return;
    }

    if (this.profileForm.invalid) {
      this.profileForm.markAllAsTouched();
      this.errorMessage = 'Please check the highlighted fields before saving.';
      return;
    }

    this.saving = true;

    const profile = this.buildProfile();

    const request = this.profileExists
      ? this.profileService.updateProfile(profile)
      : this.profileService.createProfile(profile);

    request.subscribe({
      next: () => {
        this.profileExists = true;
        this.successMessage = 'Profile saved successfully.';
        this.saving = false;
        onSuccess?.();
      },
      error: (error: HttpErrorResponse) => {
        this.errorMessage = this.saveErrorMessage(error);
        this.saving = false;
      }
    });
  }

  private buildProfile(): StudentProfile {
    const value = this.profileForm.getRawValue();

    return {
      firstName: value.firstName!.trim(),
      lastName: value.lastName!.trim(),
      email: value.email!.trim(),
      phone: value.phone?.trim() ?? '',
      cinOrPassport: value.cinOrPassport!.trim(),
      dateOfBirth: value.dateOfBirth || null,
      address: value.address?.trim() ?? '',
      diplomaType: value.diplomaType as StudentProfile['diplomaType'],
      diplomaName: value.diplomaName?.trim() ?? '',
      institution: value.institution?.trim() ?? '',
      graduationYear: value.graduationYear,
      firstYearGrade: value.firstYearGrade,
      secondYearGrade: value.secondYearGrade
    };
  }

  private saveErrorMessage(error: HttpErrorResponse): string {
    if (error.status === 409) {
      return this.profileExists
        ? 'Votre profil a déjà été confirmé et ne peut plus être modifié.'
        : 'A profile already exists. Reload the page and try again.';
    }

    if (error.status === 400) {
      return 'Some information is invalid. Please check the form.';
    }

    if (error.status === 401 || error.status === 403) {
      return 'Your session is not authorized. Please log in again.';
    }

    return 'Unable to save your profile.';
  }

  confirmAndGoToCandidature(): void {
    this.successMessage = '';
    this.errorMessage = '';

    if (this.profileFinalized) {
      this.goToCandidature();
      return;
    }

    if (this.profileForm.invalid) {
      this.profileForm.markAllAsTouched();
      this.errorMessage =
        'Please check the highlighted fields before finalizing your profile.';
      return;
    }

    if (!this.documentExists) {
      this.errorMessage =
        'Please upload your supporting PDF before finalizing your profile.';
      return;
    }

    this.showFinalizeDialog = true;
  }

  cancelFinalize(): void {
    if (!this.finalizing) {
      this.showFinalizeDialog = false;
    }
  }

  finalizeProfile(): void {
    if (this.finalizing || this.saving) {
      return;
    }

    const profile = this.buildProfile();

    this.finalizing = true;
    this.errorMessage = '';

    const save$ = this.profileExists
      ? this.profileService.updateProfile(profile)
      : this.profileService.createProfile(profile);

    save$.subscribe({
      next: () => {
        this.profileExists = true;

        this.profileService.confirmProfile().subscribe({
          next: saved => {
            this.finalizing = false;
            this.showFinalizeDialog = false;
            this.applyFinalizedState(saved);
            this.successMessage =
              'Votre profil a été confirmé et verrouillé.';
            this.router.navigate(['/candidature']);
          },
          error: (error: HttpErrorResponse) => {
            this.finalizing = false;
            this.showFinalizeDialog = false;
            this.errorMessage = error.status === 400
              ? 'Votre profil est incomplet. Complétez tous les champs requis avant de le confirmer.'
              : error.status === 409
                ? 'Votre profil a déjà été confirmé.'
                : 'Impossible de confirmer votre profil. Veuillez réessayer.';
          }
        });
      },
      error: (error: HttpErrorResponse) => {
        this.finalizing = false;
        this.showFinalizeDialog = false;
        this.errorMessage = this.saveErrorMessage(error);
      }
    });
  }

  goToCandidature(): void {
    this.router.navigate(['/candidature']);
  }

  private applyFinalizedState(profile: StudentProfile): void {
    this.profileFinalized = true;
    this.confirmedAt = profile.confirmedAt ?? new Date().toISOString();
    this.profileForm.disable();
  }

  onDocumentSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;

    this.selectedFile = null;
    this.documentMessage = '';

    if (!file) {
      return;
    }

    if (!file.name.toLowerCase().endsWith('.pdf') || file.type && file.type !== 'application/pdf') {
      this.documentMessage = 'Only PDF files are allowed.';
      input.value = '';
      return;
    }

    if (file.size > this.maxFileSize) {
      this.documentMessage = 'The PDF must not exceed 2 MB.';
      input.value = '';
      return;
    }

    if (file.size === 0) {
      this.documentMessage = 'The selected file is empty.';
      input.value = '';
      return;
    }

    this.selectedFile = file;
    this.documentMessage = 'PDF selected successfully.';
  }

  uploadDocument(): void {
    this.documentMessage = '';

    if (this.profileFinalized) {
      this.documentMessage =
        'Votre profil a déjà été confirmé et ne peut plus être modifié.';
      return;
    }

    if (!this.profileExists) {
      this.documentMessage = 'Save your student profile before uploading a document.';
      return;
    }

    const file = this.selectedFile;

    if (!file) {
      this.documentMessage = 'Please select a PDF file first.';
      return;
    }

    const fileName = file.name;
    this.uploading = true;

    this.profileService.uploadDocument(file).subscribe({
      next: () => {
        this.documentExists = true;
        this.documentName = fileName;
        this.documentMessage = 'Document uploaded successfully.';
        this.selectedFile = null;
        this.uploading = false;
        this.previewDocument();
      },
      error: (error: HttpErrorResponse) => {
        if (error.status === 400) {
          this.documentMessage = 'The PDF is invalid or exceeds the 2 MB limit.';
        } else if (error.status === 404) {
          this.documentMessage = 'Please save your student profile before uploading.';
        } else if (error.status === 401 || error.status === 403) {
          this.documentMessage = 'Your session is not authorized. Please log in again.';
        } else {
          this.documentMessage = 'Document upload failed. Please try again.';
        }

        this.uploading = false;
      }
    });
  }

  previewDocument(): void {
    this.profileService.getDocument().subscribe({
      next: (blob: Blob) => {
        this.clearDocumentPreview();

        this.documentObjectUrl = URL.createObjectURL(
          new Blob([blob], { type: 'application/pdf' })
        );

        this.documentPreviewUrl =
          this.sanitizer.bypassSecurityTrustResourceUrl(this.documentObjectUrl);
      },
      error: (error: HttpErrorResponse) => {
        this.errorMessage = error.status === 404
          ? 'No document has been uploaded yet.'
          : 'Unable to preview the document.';
      }
    });
  }

  private clearDocumentPreview(): void {
    if (this.documentObjectUrl) {
      URL.revokeObjectURL(this.documentObjectUrl);
      this.documentObjectUrl = null;
    }

    this.documentPreviewUrl = null;
  }
}
