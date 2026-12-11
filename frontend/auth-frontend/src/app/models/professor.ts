import { FormationType } from './candidature';

export interface ProfessorFiliere {
  id: number;
  name: string;
  description: string;
  formationType: FormationType;
}

export interface Professor {
  id: number;
  keycloakId: string;
  firstName: string;
  lastName: string;
  email: string;
  active: boolean;
  filieres: ProfessorFiliere[];
  createdAt: string;
}

export interface ProfessorCreateRequest {
  firstName: string;
  lastName: string;
  email: string;
  temporaryPassword: string;
  filiereIds: number[];
}

export interface ProfessorUpdateRequest {
  firstName: string;
  lastName: string;
  filiereIds: number[];
  active: boolean;
}
