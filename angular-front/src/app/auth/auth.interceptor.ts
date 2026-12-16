import {HttpInterceptorFn} from '@angular/common/http';
import {inject} from '@angular/core';
import {from, switchMap} from 'rxjs';
import {GATEWAY_URL} from '../config';
import {AuthService} from './auth.service';

/** Ajoute le token Keycloak (Bearer) à tous les appels vers l'API Gateway. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith(GATEWAY_URL)) {
    return next(req);
  }
  const auth = inject(AuthService);
  return from(auth.getToken()).pipe(
    switchMap(token => next(req.clone({setHeaders: {Authorization: `Bearer ${token}`}})))
  );
};
