import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api, CANAUX, Compte, Demande, LIBELLES, messageErreur, Notification, TYPES_COMPTE } from './api';

@Component({
  selector: 'app-client',
  imports: [FormsModule, DatePipe, DecimalPipe],
  template: `
    <h1>Mon espace</h1>
    @if (erreur()) { <p class="alerte erreur" role="alert">{{ erreur() }}</p> }

    <section>
      <h2>Mes comptes</h2>
      @if (comptesIndisponibles()) { <p>Vos comptes sont momentanément indisponibles.</p> }
      <dl class="comptes">
        @for (c of comptes(); track c.accountId) {
          <div><dt>{{ types[c.type] }}</dt><dd>{{ c.balance | number: '1.2-2' }} {{ c.currency }}</dd></div>
        }
      </dl>
    </section>

    <div class="colonnes">
      <section>
        <h2>Demander un crédit</h2>
        @if (reference()) {
          <p class="alerte succes" role="status">
            Demande enregistrée. Votre référence : <strong>{{ reference() }}</strong>
          </p>
        }
        @if (!aConfirmer()) {
          <form #f="ngForm" (ngSubmit)="aConfirmer.set(true); reference.set('')">
            <label>Montant (DH)
              <input name="montant" type="number" required min="1000" max="1000000" step="0.01" [(ngModel)]="montant">
            </label>
            <label>Durée (mois)
              <input name="duree" type="number" required min="6" max="300" step="1" [(ngModel)]="duree">
            </label>
            <p class="aide">De 1 000 à 1 000 000 DH, sur 6 à 300 mois.</p>
            <button [disabled]="f.invalid">Continuer</button>
          </form>
        } @else {
          <p>Vous demandez <strong>{{ montant | number }} DH</strong> sur <strong>{{ duree }} mois</strong>.</p>
          <div class="actions">
            <button (click)="deposer()" [disabled]="envoi()">Confirmer le dépôt</button>
            <button class="secondaire" (click)="aConfirmer.set(false)" [disabled]="envoi()">Modifier</button>
          </div>
        }
      </section>

      <section>
        <h2>Telegram</h2>
        <p>Associez votre compte pour déposer et suivre vos demandes depuis le chatbot.</p>
        @if (code(); as c) {
          <p>Envoyez ce message au bot avant {{ c.expireLe | date: 'HH:mm' }} :</p>
          <p class="code">/start {{ c.code }}</p>
        }
        <button class="secondaire" (click)="associer()">{{ code() ? 'Nouveau code' : 'Associer Telegram' }}</button>
      </section>
    </div>

    <section>
      <div class="titre"><h2>Mes demandes</h2><button class="secondaire" (click)="charger()">Actualiser</button></div>
      <div class="defile">
        <table>
          <thead><tr><th>Référence</th><th>Dépôt</th><th>Canal</th><th class="nombre">Montant (DH)</th>
            <th class="nombre">Mois</th><th>Statut</th><th>Motif</th></tr></thead>
          <tbody>
            @for (d of demandes(); track d.reference) {
              <tr><td>{{ d.reference }}</td><td>{{ d.dateDepot | date: 'dd/MM/yyyy HH:mm' }}</td><td>{{ canaux[d.canal] }}</td>
                <td class="nombre">{{ d.montant | number }}</td><td class="nombre">{{ d.dureeMois }}</td>
                <td><span class="statut" [class]="d.statut">{{ libelles[d.statut] }}</span></td><td>{{ d.motif }}</td></tr>
            } @empty { <tr><td colspan="7">Aucune demande pour le moment.</td></tr> }
          </tbody>
        </table>
      </div>
    </section>

    <section>
      <h2>Notifications</h2>
      <ul class="notifications">
        @for (n of notifications(); track n.id) {
          <li>{{ n.message }} <time>{{ n.date | date: 'dd/MM/yyyy HH:mm' }}</time></li>
        } @empty { <li>Aucune notification.</li> }
      </ul>
    </section>
  `,
})
export class Client {
  private api = inject(Api);
  libelles = LIBELLES;
  canaux = CANAUX;
  types = TYPES_COMPTE;
  montant: number | null = null;
  duree: number | null = null;
  aConfirmer = signal(false);
  envoi = signal(false);
  reference = signal('');
  erreur = signal('');
  code = signal<{ code: string; expireLe: string } | null>(null);
  demandes = signal<Demande[]>([]);
  comptes = signal<Compte[]>([]);
  comptesIndisponibles = signal(false);
  notifications = signal<Notification[]>([]);

  constructor() {
    this.charger();
  }

  charger() {
    this.erreur.set('');
    this.api.mesDemandes().subscribe({ next: (d) => this.demandes.set(d), error: this.echec });
    // Une panne des comptes ne doit pas gêner la demande de crédit
    this.api.mesComptes().subscribe({
      next: (c) => { this.comptes.set(c); this.comptesIndisponibles.set(false); },
      error: () => this.comptesIndisponibles.set(true),
    });
    this.api.notifications().subscribe({ next: (n) => this.notifications.set(n), error: this.echec });
  }

  deposer() {
    this.envoi.set(true);
    this.erreur.set('');
    this.api.deposer(this.montant!, this.duree!).subscribe({
      next: (d) => {
        this.reference.set(d.reference);
        this.montant = this.duree = null;
        this.fin();
        this.charger();
      },
      error: (e) => {
        this.fin();
        this.echec(e);
      },
    });
  }

  associer() {
    this.api.codeTelegram().subscribe({ next: (c) => this.code.set(c), error: this.echec });
  }

  private fin() {
    this.envoi.set(false);
    this.aConfirmer.set(false);
  }

  private echec = (e: any) => this.erreur.set(messageErreur(e));
}
