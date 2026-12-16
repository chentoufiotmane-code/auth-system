import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { AdminCandidature } from '../models/candidature';
import {
  Professor,
  ProfessorCreateRequest,
  ProfessorFiliere,
  ProfessorUpdateRequest,
} from '../models/professor';

@Injectable({
  providedIn: 'root',
})
export class ProfessorService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiBaseUrl;

  // ---------------------------------------------------------------------------
  // SUPER ADMIN
  // ---------------------------------------------------------------------------
  getAllProfessors(): Observable<Professor[]> {
    return this.http.get<Professor[]>(
      `${this.baseUrl}/api/super-admin/professeurs`
    );
  }

  createProfessor(request: ProfessorCreateRequest): Observable<Professor> {
    return this.http.post<Professor>(
      `${this.baseUrl}/api/super-admin/professeurs`,
      request
    );
  }

  updateProfessor(
    id: number,
    request: ProfessorUpdateRequest
  ): Observable<Professor> {
    return this.http.put<Professor>(
      `${this.baseUrl}/api/super-admin/professeurs/${id}`,
      request
    );
  }

  setProfessorStatus(id: number, active: boolean): Observable<Professor> {
    return this.http.put<Professor>(
      `${this.baseUrl}/api/super-admin/professeurs/${id}/statut`,
      { active }
    );
  }

  /** Every filière of both formation types (assignment screen). */
  getAllFilieres(): Observable<ProfessorFiliere[]> {
    return this.http.get<ProfessorFiliere[]>(
      `${this.baseUrl}/api/super-admin/filieres`
    );
  }

  // ---------------------------------------------------------------------------
  // PROFESSOR
  // ---------------------------------------------------------------------------
  getMyFilieres(): Observable<ProfessorFiliere[]> {
    return this.http.get<ProfessorFiliere[]>(
      `${this.baseUrl}/api/professeur/mes-filieres`
    );
  }

  getMyCandidatures(): Observable<AdminCandidature[]> {
    return this.http.get<AdminCandidature[]>(
      `${this.baseUrl}/api/professeur/candidatures`
    );
  }

  /** Excel list of candidates of one of the professor's filières. */
  exportFiliereCandidates(filiereId: number): Observable<Blob> {
    return this.http.get(
      `${this.baseUrl}/api/professeur/candidatures/export/${filiereId}`,
      { responseType: 'blob' }
    );
  }

  /** ZIP: Excel list + PDF dossier of every candidate of a filière. */
  exportFiliereBundle(filiereId: number): Observable<Blob> {
    return this.http.get(
      `${this.baseUrl}/api/professeur/candidatures/export/${filiereId}/avec-dossiers`,
      { responseType: 'blob' }
    );
  }

  getStudentDocument(studentId: number): Observable<Blob> {
    return this.http.get(
      `${this.baseUrl}/api/professeur/candidatures/document/${studentId}`,
      { responseType: 'blob' }
    );
  }
}
