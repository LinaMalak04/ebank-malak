import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api, CANAUX, Compte, Demande, LIBELLES, messageErreur, Statistiques, Statut, TYPES_COMPTE } from './api';

@Component({
  selector: 'app-conseiller',
  imports: [FormsModule, DatePipe, DecimalPipe],
  template: `
    <div class="titre">
      <h1>Tableau de bord</h1>
      <form class="filtre" (ngSubmit)="charger()">
        <label>Déposées du <input type="date" name="du" [(ngModel)]="du"></label>
        <label>au <input type="date" name="au" [(ngModel)]="au"></label>
        <button>Filtrer</button>
        <button type="button" class="secondaire" (click)="du = au = ''; charger()">Tout afficher</button>
        <button type="button" class="secondaire" (click)="exporter()" [disabled]="!demandes().length">Exporter en CSV</button>
      </form>
    </div>
    @if (erreur()) { <p class="alerte erreur" role="alert">{{ erreur() }}</p> }

    @if (stats(); as s) {
      <dl class="indicateurs">
        <div><dt>En attente</dt><dd>{{ s.enAttente }}</dd></div>
        <div><dt>Acceptées</dt><dd>{{ s.acceptees }}</dd></div>
        <div><dt>Refusées</dt><dd>{{ s.refusees }}</dd></div>
        <div><dt>Délai moyen de décision</dt><dd>{{ delai(s.delaiMoyenSecondes) }}</dd></div>
      </dl>
    }

    <section>
      <h2>Demandes</h2>
      <div class="defile">
        <table>
          <thead><tr><th>Référence</th><th>Client</th><th>Dépôt</th><th>Canal</th><th class="nombre">Montant (DH)</th>
            <th class="nombre">Mois</th><th>Statut</th><th>Décision</th></tr></thead>
          <tbody>
            @for (d of demandes(); track d.reference) {
              <tr><td>{{ d.reference }}</td><td>{{ d.clientNom }}</td><td>{{ d.dateDepot | date: 'dd/MM/yyyy HH:mm' }}</td>
                <td>{{ canaux[d.canal] }}</td><td class="nombre">{{ d.montant | number }}</td><td class="nombre">{{ d.dureeMois }}</td>
                <td><span class="statut" [class]="d.statut">{{ libelles[d.statut] }}</span></td>
                <td>
                  @if (d.statut !== 'EN_ATTENTE') { {{ d.motif }} }
                  @else if (enCours() === d.reference) {
                    <div class="decision">
                      <input placeholder="Motif (obligatoire)" aria-label="Motif" maxlength="255" [(ngModel)]="motif">
                      <button (click)="decider(d, 'ACCEPTEE')" [disabled]="!motif.trim()">Accepter</button>
                      <button class="danger" (click)="decider(d, 'REFUSEE')" [disabled]="!motif.trim()">Refuser</button>
                    </div>
                  } @else { <button class="secondaire" (click)="enCours.set(d.reference); motif = ''">Traiter</button> }
                </td></tr>
            } @empty { <tr><td colspan="8">Aucune demande sur cette période.</td></tr> }
          </tbody>
        </table>
      </div>
    </section>

    <section>
      <h2>Comptes des clients</h2>
      <div class="defile">
        <table>
          <thead><tr><th>Client</th><th>Type</th><th class="nombre">Solde</th></tr></thead>
          <tbody>
            @for (c of comptes(); track c.accountId) {
              <tr><td>{{ c.customer?.firstName }} {{ c.customer?.lastName }}</td><td>{{ types[c.type] }}</td>
                <td class="nombre">{{ c.balance | number: '1.2-2' }} {{ c.currency }}</td></tr>
            } @empty { <tr><td colspan="3">{{ comptesIndisponibles() ? 'Comptes momentanément indisponibles.' : 'Aucun compte.' }}</td></tr> }
          </tbody>
        </table>
      </div>
    </section>
  `,
})
export class Conseiller {
  private api = inject(Api);
  libelles = LIBELLES;
  canaux = CANAUX;
  types = TYPES_COMPTE;
  du = '';
  au = '';
  motif = '';
  enCours = signal('');
  erreur = signal('');
  stats = signal<Statistiques | null>(null);
  demandes = signal<Demande[]>([]);
  comptes = signal<Compte[]>([]);
  comptesIndisponibles = signal(false);

  constructor() {
    this.charger();
    this.chargerComptes();
  }

  charger() {
    this.erreur.set('');
    this.api.statistiques(this.du, this.au).subscribe({ next: (s) => this.stats.set(s), error: this.echec });
    this.api.demandes(this.du, this.au).subscribe({ next: (d) => this.demandes.set(d), error: this.echec });
  }

  private chargerComptes() {
    this.api.comptes().subscribe({ next: (c) => this.comptes.set(c), error: () => this.comptesIndisponibles.set(true) });
  }

  decider(d: Demande, decision: Statut) {
    this.api.decider(d.reference, decision, this.motif.trim()).subscribe({
      next: () => {
        this.enCours.set('');
        this.charger();
      },
      error: this.echec,
    });
  }

  /** Exporte les demandes affichées. Le BOM et les points-virgules permettent l'ouverture directe dans Excel en français. */
  exporter() {
    const entetes = ['Référence', 'Client', 'Dépôt', 'Canal', 'Montant (DH)', 'Mois', 'Statut', 'Motif'];
    const lignes = this.demandes().map((d) => [
      d.reference, d.clientNom, new Date(d.dateDepot).toLocaleString('fr-FR'), this.canaux[d.canal],
      String(d.montant).replace('.', ','), d.dureeMois, this.libelles[d.statut], d.motif ?? '',
    ]);
    // Une apostrophe empêche Excel d'exécuter un texte saisi comme une formule
    const cellule = (v: string | number) => `"${String(v).replace(/^[=+\-@\t\r]/, "'$&").replace(/"/g, '""')}"`;
    const csv = '\uFEFF' + [entetes, ...lignes].map((l) => l.map(cellule).join(';')).join('\r\n');
    const lien = document.createElement('a');
    lien.href = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8' }));
    lien.download = 'demandes-credit.csv';
    lien.click();
    URL.revokeObjectURL(lien.href);
  }

  delai(secondes: number | null): string {
    if (secondes === null) return '–';
    if (secondes < 60) return `${Math.round(secondes)} s`;
    const minutes = Math.round(secondes / 60);
    if (minutes < 60) return `${minutes} min`;
    if (minutes < 1440) return `${Math.floor(minutes / 60)} h ${minutes % 60} min`;
    return `${(minutes / 1440).toFixed(1).replace('.', ',')} j`;
  }

  private echec = (e: any) => this.erreur.set(messageErreur(e));
}
