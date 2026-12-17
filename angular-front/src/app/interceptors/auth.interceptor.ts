import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { AuthService } from '../services/auth.service';
import { GATEWAY_URL } from '../services/ebank.service';

/** Le jeton n'est envoyé qu'à la gateway. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith(GATEWAY_URL)) {
    return next(req);
  }
  return from(inject(AuthService).getToken()).pipe(
    switchMap((token) => next(req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }))),
  );
};
