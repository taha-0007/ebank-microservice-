import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { AccountStats } from '../models/credit-application';

@Injectable({ providedIn: 'root' })
export class AnalyticsService {
  private readonly http = inject(HttpClient);

  getStats(): Observable<AccountStats[]> {
    return this.http.get<AccountStats[]>('http://localhost:9999/analytics-service/api/analytics/stats');
  }
}
