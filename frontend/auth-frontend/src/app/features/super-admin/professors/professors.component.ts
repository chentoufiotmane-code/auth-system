import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { FormationType } from '../../../models/candidature';
import {
  Professor,
  ProfessorFiliere,
} from '../../../models/professor';
import { ProfessorService } from '../../../services/professor.service';

interface ProfessorFormModel {
  firstName: string;
  lastName: string;
  email: string;
  temporaryPassword: string;
  filiereIds: number[];
  active: boolean;
}

@Component({
  selector: 'app-super-admin-professors',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './professors.component.html',
  styleUrl: './professors.component.css',
})
export class ProfessorsComponent implements OnInit {
  private readonly professorService = inject(ProfessorService);

  loading = true;
  saving = false;
  togglingId: number | null = null;
  errorMessage = '';
  successMessage = '';

  professors: Professor[] = [];
  filieres: ProfessorFiliere[] = [];
  searchTerm = '';

  // Form modal
  formOpen = false;
  editing: Professor | null = null;
  formError = '';
  form: ProfessorFormModel = this.emptyForm();

  ngOnInit(): void {
    this.loadAll();
  }

  loadAll(): void {
    this.loading = true;
    this.errorMessage = '';

    this.professorService.getAllFilieres().subscribe({
      next: (filieres) => {
        this.filieres = filieres;
        this.loadProfessors();
      },
      error: () => {
        this.errorMessage =
          'Impossible de charger les filières. Assurez-vous d\'avoir le rôle ADMIN.';
        this.loading = false;
      },
    });
  }

  private loadProfessors(): void {
    this.professorService.getAllProfessors().subscribe({
      next: (professors) => {
        this.professors = professors;
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage = this.readError(
          err,
          'Impossible de charger les professeurs.'
        );
        this.loading = false;
      },
    });
  }

  get filteredProfessors(): Professor[] {
    const term = this.searchTerm.toLowerCase().trim();
    if (!term) {
      return this.professors;
    }

    return this.professors.filter(
      (professor) =>
        professor.firstName.toLowerCase().includes(term) ||
        professor.lastName.toLowerCase().includes(term) ||
        professor.email.toLowerCase().includes(term) ||
        professor.filieres.some((f) => f.name.toLowerCase().includes(term))
    );
  }

  get activeCount(): number {
    return this.professors.filter((p) => p.active).length;
  }

  get assignedFilieresCount(): number {
    const ids = new Set<number>();
    this.professors.forEach((p) => p.filieres.forEach((f) => ids.add(f.id)));
    return ids.size;
  }

  get initialeFilieres(): ProfessorFiliere[] {
    return this.filieres.filter((f) => f.formationType === 'INITIALE');
  }

  get amenageFilieres(): ProfessorFiliere[] {
    return this.filieres.filter((f) => f.formationType === 'TEMPS_AMENAGE');
  }

  openCreate(): void {
    this.editing = null;
    this.form = this.emptyForm();
    this.formError = '';
    this.formOpen = true;
  }

  openEdit(professor: Professor): void {
    this.editing = professor;
    this.form = {
      firstName: professor.firstName,
      lastName: professor.lastName,
      email: professor.email,
      temporaryPassword: '',
      filiereIds: professor.filieres.map((f) => f.id),
      active: professor.active,
    };
    this.formError = '';
    this.formOpen = true;
  }

  closeForm(): void {
    this.formOpen = false;
    this.editing = null;
    this.formError = '';
  }

  toggleFiliere(filiereId: number): void {
    const index = this.form.filiereIds.indexOf(filiereId);

    if (index >= 0) {
      this.form.filiereIds.splice(index, 1);
      return;
    }

    if (this.form.filiereIds.length >= 2) {
      this.formError =
        'Un professeur peut gérer au maximum 2 filières. Décochez-en une d\'abord.';
      return;
    }

    this.form.filiereIds.push(filiereId);
    this.formError = '';
  }

  isFiliereSelected(filiereId: number): boolean {
    return this.form.filiereIds.includes(filiereId);
  }

  save(): void {
    this.formError = '';

    if (!this.form.firstName.trim() || !this.form.lastName.trim()) {
      this.formError = 'Le prénom et le nom sont obligatoires.';
      return;
    }

    if (this.form.filiereIds.length === 0) {
      this.formError = 'Sélectionnez au moins une filière.';
      return;
    }

    if (this.form.filiereIds.length > 2) {
      this.formError = 'Un professeur peut gérer au maximum 2 filières.';
      return;
    }

    if (!this.editing && !this.form.email.trim()) {
      this.formError = 'L\'email est obligatoire.';
      return;
    }

    if (!this.editing && this.form.temporaryPassword.length < 8) {
      this.formError =
        'Le mot de passe temporaire doit contenir au moins 8 caractères.';
      return;
    }

    this.saving = true;

    if (this.editing) {
      this.professorService
        .updateProfessor(this.editing.id, {
          firstName: this.form.firstName.trim(),
          lastName: this.form.lastName.trim(),
          filiereIds: this.form.filiereIds,
          active: this.form.active,
        })
        .subscribe({
          next: () => this.afterSave('Professeur mis à jour avec succès.'),
          error: (err: HttpErrorResponse) =>
            this.afterSaveError(err, 'Échec de la mise à jour du professeur.'),
        });
      return;
    }

    this.professorService
      .createProfessor({
        firstName: this.form.firstName.trim(),
        lastName: this.form.lastName.trim(),
        email: this.form.email.trim(),
        temporaryPassword: this.form.temporaryPassword,
        filiereIds: this.form.filiereIds,
      })
      .subscribe({
        next: () =>
          this.afterSave(
            'Professeur créé. Communiquez-lui son mot de passe temporaire : il devra le changer à la première connexion.'
          ),
        error: (err: HttpErrorResponse) =>
          this.afterSaveError(err, 'Échec de la création du professeur.'),
      });
  }

  toggleStatus(professor: Professor): void {
    this.togglingId = professor.id;
    this.errorMessage = '';
    this.successMessage = '';

    this.professorService
      .setProfessorStatus(professor.id, !professor.active)
      .subscribe({
        next: (updated) => {
          this.replaceProfessor(updated);
          this.togglingId = null;
          this.successMessage = updated.active
            ? 'Compte professeur réactivé.'
            : 'Compte professeur désactivé.';
        },
        error: (err: HttpErrorResponse) => {
          this.togglingId = null;
          this.errorMessage = this.readError(
            err,
            'Échec de la modification du statut.'
          );
        },
      });
  }

  getFormationLabel(formationType: FormationType): string {
    return formationType === 'INITIALE'
      ? 'Formation Initiale'
      : 'Formation Temps Aménagé';
  }

  private afterSave(message: string): void {
    this.saving = false;
    this.formOpen = false;
    this.editing = null;
    this.successMessage = message;
    this.loadProfessors();
  }

  private afterSaveError(err: HttpErrorResponse, fallback: string): void {
    this.saving = false;
    this.formError = this.readError(err, fallback);
  }

  private replaceProfessor(updated: Professor): void {
    const index = this.professors.findIndex((p) => p.id === updated.id);
    if (index >= 0) {
      this.professors[index] = updated;
    }
  }

  private readError(err: HttpErrorResponse, fallback: string): string {
    const detail = err.error?.detail ?? err.error?.message;
    return typeof detail === 'string' && detail.trim() ? detail : fallback;
  }

  private emptyForm(): ProfessorFormModel {
    return {
      firstName: '',
      lastName: '',
      email: '',
      temporaryPassword: '',
      filiereIds: [],
      active: true,
    };
  }
}
