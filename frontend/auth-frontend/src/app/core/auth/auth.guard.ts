import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (!auth.isAuthenticated()) {
    void auth.login(state.url);
    return false;
  }

  // Admins operate exclusively through the admin panel, never the student pages.
  if (auth.hasRole('ADMIN')) {
    return router.parseUrl('/admin');
  }

  // Professors only manage the candidatures of their filières.
  if (auth.hasRole('PROFESSEUR')) {
    return router.parseUrl('/professeur');
  }

  return true;
};
