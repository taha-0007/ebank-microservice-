import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import {
  CreditApplication,
  CreditDashboard,
  CreditStatus,
  TelegramBindCode,
} from '../models/credit-application';

const API_URL = 'http://localhost:9999';

@Injectable({ providedIn: 'root' })
export class CreditService {
  private readonly http = inject(HttpClient);
  private readonly applicationsUrl = `${API_URL}/credit-service/api/credit-applications`;

  createApplication(amount: number, durationMonths: number): Observable<CreditApplication> {
    return this.http.post<CreditApplication>(this.applicationsUrl, { amount, durationMonths });
  }

  myApplications(): Observable<CreditApplication[]> {
    return this.http.get<CreditApplication[]>(`${this.applicationsUrl}/my`);
  }

  createTelegramBindCode(): Observable<TelegramBindCode> {
    return this.http.post<TelegramBindCode>(`${API_URL}/credit-service/api/telegram/bind-code`, {});
  }

  advisorApplications(): Observable<CreditApplication[]> {
    return this.http.get<CreditApplication[]>(`${API_URL}/credit-service/api/advisor/applications`);
  }

  advisorDashboard(from: string, to: string): Observable<CreditDashboard> {
    let params = new HttpParams();
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    return this.http.get<CreditDashboard>(`${API_URL}/credit-service/api/advisor/dashboard`, {
      params,
    });
  }

  decideApplication(
    id: number,
    status: Exclude<CreditStatus, 'PENDING'>,
    rejectionReason: string | null,
  ): Observable<CreditApplication> {
    return this.http.post<CreditApplication>(
      `${API_URL}/credit-service/api/advisor/applications/${id}/decide`,
      { status, rejectionReason },
    );
  }
}
