import { inject } from '@angular/core';
import { HttpInterceptorFn } from '@angular/common/http';
import { CanActivateFn, Router } from '@angular/router';
import { from, switchMap } from 'rxjs';
import Keycloak from 'keycloak-js';

export const GATEWAY = 'http://localhost:9999';

export const keycloak = new Keycloak({
  url: 'http://localhost:8180',
  realm: 'ebank-realm',
  clientId: 'ebank-angular',
});

/** Redirige vers Keycloak si l'utilisateur n'est pas connecté (Authorization Code + PKCE). */
export const connecter = () =>
  keycloak.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false });

/** Ajoute le jeton, uniquement pour les appels vers notre Gateway. */
export const jetonInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith(GATEWAY + '/')) return next(req);
  const jeton = keycloak
    .updateToken(30)
    .then(() => keycloak.token)
    .catch(() => keycloak.login().then(() => undefined));
  return from(jeton).pipe(
    switchMap((t) => next(t ? req.clone({ setHeaders: { Authorization: `Bearer ${t}` } }) : req)),
  );
};

/** Confort d'affichage : la vraie protection est faite par les microservices. */
export const role = (nom: string): CanActivateFn => () =>
  keycloak.hasRealmRole(nom) || inject(Router).parseUrl('/');
