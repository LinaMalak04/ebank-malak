import { registerLocaleData } from '@angular/common';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import localeFr from '@angular/common/locales/fr';
import { LOCALE_ID, provideZoneChangeDetection } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';
import { App, routes } from './app/app';
import { connecter, jetonInterceptor } from './app/auth';

registerLocaleData(localeFr);

connecter()
  .then(() =>
    bootstrapApplication(App, {
      providers: [
        provideZoneChangeDetection({ eventCoalescing: true }),
        provideRouter(routes),
        provideHttpClient(withInterceptors([jetonInterceptor])),
        { provide: LOCALE_ID, useValue: 'fr' },
      ],
    }),
  )
  .catch((e) => {
    console.error(e);
    document.querySelector('app-root')!.textContent =
      'Connexion impossible : vérifiez que Keycloak est démarré sur le port 8180.';
  });
