import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  AdminCandidature,
  CandidatureRequest,
  CandidatureResponse,
  Filiere,
  FiliereCandidatureStats,
} from '../models/candidature';

@Injectable({
  providedIn: 'root'
})
export class CandidatureService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiBaseUrl;

  // STUDENT ENDPOINTS
  getMyCandidature(): Observable<CandidatureResponse> {
    return this.http.get<CandidatureResponse>(`${this.baseUrl}/api/candidatures/me`);
  }

  submitCandidature(request: CandidatureRequest): Observable<CandidatureResponse> {
    return this.http.post<CandidatureResponse>(`${this.baseUrl}/api/candidatures`, request);
  }

  cancelMyCandidature(): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/api/candidatures/me`);
  }

  downloadReceipt(): Observable<Blob> {
    return this.http.get(`${this.baseUrl}/api/candidatures/me/receipt`, {
      responseType: 'blob'
    });
  }

  // Filières are already scoped to this instance's formation type by the backend.
  getActiveFilieres(): Observable<Filiere[]> {
    return this.http.get<Filiere[]>(`${this.baseUrl}/api/filieres`);
  }

  // ADMIN ENDPOINTS
  getAllCandidatures(): Observable<AdminCandidature[]> {
    return this.http.get<AdminCandidature[]>(`${this.baseUrl}/api/admin/candidatures`);
  }

  getFiliereStats(): Observable<FiliereCandidatureStats[]> {
    return this.http.get<FiliereCandidatureStats[]>(
      `${this.baseUrl}/api/admin/candidatures/stats/filieres`
    );
  }

  /** Excel list of every candidate who chose a given filière. */
  exportFiliereCandidates(filiereId: number): Observable<Blob> {
    return this.http.get(
      `${this.baseUrl}/api/admin/candidatures/export/${filiereId}`,
      { responseType: 'blob' }
    );
  }

  /** ZIP: Excel list + PDF dossier of every candidate of a filière. */
  exportFiliereBundle(filiereId: number): Observable<Blob> {
    return this.http.get(
      `${this.baseUrl}/api/admin/candidatures/export/${filiereId}/avec-dossiers`,
      { responseType: 'blob' }
    );
  }

  getAdminStudentDocument(studentId: number): Observable<Blob> {
    return this.http.get(
      `${this.baseUrl}/api/admin/candidatures/document/${studentId}`,
      { responseType: 'blob' }
    );
  }
}
