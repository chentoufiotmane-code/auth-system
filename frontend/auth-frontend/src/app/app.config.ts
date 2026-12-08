import { ApplicationConfig, inject, provideAppInitializer, provideZoneChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { routes } from './app.routes';
import { authInterceptor } from './core/auth/auth.interceptor';
import { AuthService } from './core/auth/auth.service';
import { InstanceConfigService } from './services/instance-config.service';

export const appConfig: ApplicationConfig = {
  providers: [
    provideZoneChangeDetection({
      eventCoalescing: true,
    }),
    provideRouter(routes),
    provideHttpClient(withInterceptors([authInterceptor])),
    provideAppInitializer(() => {
      const instanceConfig = inject(InstanceConfigService);
      const auth = inject(AuthService);

      // The public instance config is fetched before authentication so the
      // whole UI already knows which formation type this deployment serves.
      return instanceConfig.load().then(() => auth.init());
    }),
  ],
};
