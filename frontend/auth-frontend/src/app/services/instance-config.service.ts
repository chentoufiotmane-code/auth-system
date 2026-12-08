import { inject, Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../environments/environment';
import { FormationType } from '../models/candidature';
import { InstanceConfig } from '../models/instance-config';

const FALLBACK_CONFIG: InstanceConfig = {
  formationType: 'INITIALE',
  label: 'Formation Initiale',
  academicYear: '2025-2026',
};

@Injectable({
  providedIn: 'root',
})
export class InstanceConfigService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiBaseUrl;

  private readonly state = signal<InstanceConfig>(FALLBACK_CONFIG);
  private loaded = false;

  readonly config = this.state.asReadonly();

  /**
   * Loads the instance configuration once, at application startup.
   * The endpoint is public, so it does not require a Keycloak session.
   */
  async load(): Promise<void> {
    if (this.loaded) {
      return;
    }

    try {
      const config = await firstValueFrom(
        this.http.get<InstanceConfig>(`${this.baseUrl}/api/public/config`)
      );
      this.state.set(config);
    } catch (error) {
      console.error(
        'Impossible de charger la configuration de l’instance, valeurs par défaut utilisées.',
        error
      );
    } finally {
      this.loaded = true;
    }
  }

  get formationType(): FormationType {
    return this.state().formationType;
  }

  get label(): string {
    return this.state().label;
  }

  get academicYear(): string {
    return this.state().academicYear;
  }
}
