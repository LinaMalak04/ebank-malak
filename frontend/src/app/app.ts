import { Component, inject } from '@angular/core';
import { Router, RouterOutlet, Routes } from '@angular/router';
import { keycloak, role } from './auth';
import { Client } from './client';
import { Conseiller } from './conseiller';

@Component({ selector: 'app-accueil', template: `<p>Votre compte n'a accès à aucun espace.</p>` })
class Accueil {}

export const routes: Routes = [
  { path: 'client', component: Client, canActivate: [role('CLIENT')] },
  { path: 'conseiller', component: Conseiller, canActivate: [role('CONSEILLER')] },
  {
    path: '',
    pathMatch: 'full',
    component: Accueil,
    canActivate: [
      () =>
        keycloak.hasRealmRole('CONSEILLER') ? inject(Router).parseUrl('/conseiller')
        : keycloak.hasRealmRole('CLIENT') ? inject(Router).parseUrl('/client')
        : true,
    ],
  },
  { path: '**', redirectTo: '' },
];

@Component({
  selector: 'app-root',
  imports: [RouterOutlet],
  template: `
    <header>
      <span class="marque">E-Bank</span>
      <span>{{ nom }}</span>
      <button class="secondaire" (click)="quitter()">Se déconnecter</button>
    </header>
    <main><router-outlet /></main>
  `,
})
export class App {
  nom = keycloak.tokenParsed?.['preferred_username'];
  quitter() {
    keycloak.logout({ redirectUri: location.origin + '/' });
  }
}
