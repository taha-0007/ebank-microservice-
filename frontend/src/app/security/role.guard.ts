import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import Keycloak from 'keycloak-js';

export const roleGuard: CanActivateFn = (route) => {
  const keycloak = inject(Keycloak);
  const router = inject(Router);
  const requiredRole = route.data['role'];
  const roles = keycloak.tokenParsed?.realm_access?.roles ?? [];

  return typeof requiredRole === 'string' && roles.includes(requiredRole)
    ? true
    : router.createUrlTree(['/access-denied']);
};
