import {inject} from '@angular/core';
import {CanActivateFn, Router} from '@angular/router';
import {AuthService} from './auth.service';

/** Garde de navigation. Le contrôle réel des droits reste fait côté serveur (Spring Security). */
export const roleGuard = (role: 'CLIENT' | 'CONSEILLER'): CanActivateFn => () => {
  const auth = inject(AuthService);
  return auth.hasRole(role) ? true : inject(Router).parseUrl('/');
};
