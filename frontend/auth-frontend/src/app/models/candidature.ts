export type FormationType = 'INITIALE' | 'TEMPS_AMENAGE';

export type CandidatureStatus = 'UNDER_REVIEW' | 'ACCEPTED' | 'REJECTED';

export interface Filiere {
  id: number;
  name: string;
  description: string;
  formationType: FormationType;
}

/**
 * A candidature always targets the formation type of the current instance.
 * The backend stamps that type, so the client only sends the chosen filières.
 */
export interface CandidatureRequest {
  filiereIds: number[];
}

export interface CandidatureChoixResponse {
  id: number;
  filiereId: number;
  filiereName: string;
  filiereDescription: string;
  formationType: FormationType;
  ordre: number;
  status: CandidatureStatus;
  rejectionReason: string | null;
  decidedAt: string | null;
}

export interface FormationCandidatureResponse {
  id: number;
  formationType: FormationType;
  status: CandidatureStatus;
  filieres: Filiere[];
  choix: CandidatureChoixResponse[];
}

export interface CandidatureResponse {
  id: number;
  academicYear: string;
  createdAt: string;
  finalized: boolean;
  confirmedAt: string | null;
  formations: FormationCandidatureResponse[];
}

/**
 * Number of distinct candidates per filière, with a decision breakdown.
 * Includes filières with no candidature yet.
 */
export interface FiliereCandidatureStats {
  filiereId: number;
  filiereName: string;
  formationType: FormationType;
  active: boolean;
  totalCandidates: number;
  underReview: number;
  accepted: number;
  rejected: number;
}

export interface AdminCandidature {
  id: number;
  studentProfileId: number;
  keycloakId: string;
  firstName: string;
  lastName: string;
  email: string;
  phone: string;
  cinOrPassport: string;
  diplomaType: string;
  diplomaName: string;
  institution: string;
  graduationYear: number;
  firstYearGrade: number;
  secondYearGrade: number;
  hasDocument: boolean;
  documentName: string;
  documentSize: number;
  academicYear: string;
  createdAt: string;
  formations: FormationCandidatureResponse[];
}
