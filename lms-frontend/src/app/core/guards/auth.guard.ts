import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { TokenStorageService } from '../services/token-storage.service';

/**
 * Functional route guard (Angular 17 style).
 * Protects authenticated-only routes — redirects to login if no valid token.
 */
export const authGuard: CanActivateFn = () => {
  const tokenStorage = inject(TokenStorageService);
  const router       = inject(Router);

  if (tokenStorage.isLoggedIn()) {
    return true;
  }

  return router.createUrlTree(['/auth/login']);
};
