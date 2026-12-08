import { FormationType } from './candidature';

/**
 * Runtime configuration returned by the backend instance this frontend is
 * connected to. Every deployment serves exactly one formation type, so the
 * UI never asks the candidate to choose between modes.
 */
export interface InstanceConfig {
  formationType: FormationType;
  label: string;
  academicYear: string;
}
