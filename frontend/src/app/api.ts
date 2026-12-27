import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { GATEWAY } from './auth';

export type Statut = 'EN_ATTENTE' | 'ACCEPTEE' | 'REFUSEE';

export interface Demande {
  reference: string;
  clientNom: string;
  montant: number;
  dureeMois: number;
  canal: 'ANGULAR' | 'TELEGRAM';
  statut: Statut;
  motif: string | null;
  dateDepot: string;
  dateDecision: string | null;
}

export interface Statistiques {
  enAttente: number;
  acceptees: number;
  refusees: number;
  delaiMoyenSecondes: number | null;
}

export interface Notification {
  id: string;
  reference: string;
  message: string;
  date: string;
}

export interface Compte {
  accountId: string;
  type: 'CURRENT_ACCOUNT' | 'SAVING_ACCOUNT';
  balance: number;
  currency: string;
  customer: { firstName: string; lastName: string } | null;
}

export const TYPES_COMPTE = { CURRENT_ACCOUNT: 'Compte courant', SAVING_ACCOUNT: 'Compte épargne' };

export const LIBELLES: Record<Statut, string> = {
  EN_ATTENTE: 'En attente',
  ACCEPTEE: 'Acceptée',
  REFUSEE: 'Refusée',
};

export const CANAUX = { ANGULAR: 'Angular', TELEGRAM: 'Telegram' };

@Injectable({ providedIn: 'root' })
export class Api {
  private http = inject(HttpClient);
  private credits = GATEWAY + '/api/credits';

  deposer(montant: number, dureeMois: number) {
    return this.http.post<Demande>(this.credits, { montant, dureeMois });
  }
  mesDemandes() {
    return this.http.get<Demande[]>(this.credits + '/mes-demandes');
  }
  notifications() {
    return this.http.get<Notification[]>(GATEWAY + '/api/notifications');
  }
  mesComptes() {
    return this.http.get<Compte[]>(GATEWAY + '/api/accounts/mes-comptes');
  }
  comptes() {
    return this.http.get<Compte[]>(GATEWAY + '/api/accounts');
  }
  codeTelegram() {
    return this.http.post<{ code: string; expireLe: string }>(GATEWAY + '/api/telegram/code', {});
  }
  demandes(du: string, au: string) {
    return this.http.get<Demande[]>(this.credits, { params: this.periode(du, au) });
  }
  statistiques(du: string, au: string) {
    return this.http.get<Statistiques>(this.credits + '/stats', { params: this.periode(du, au) });
  }
  decider(reference: string, decision: Statut, motif: string) {
    return this.http.put<Demande>(`${this.credits}/${reference}/decision`, { decision, motif });
  }

  private periode(du: string, au: string): Record<string, string> {
    return { ...(du && { du }), ...(au && { au }) };
  }
}

export function messageErreur(e: HttpErrorResponse): string {
  if (e.error?.detail) return e.error.detail;
  if (e.status === 403) return "Vous n'avez pas le droit d'effectuer cette action.";
  return 'Le service est momentanément indisponible. Réessayez plus tard.';
}
