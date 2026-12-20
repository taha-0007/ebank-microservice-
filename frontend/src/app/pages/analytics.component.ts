import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, catchError, switchMap, timer } from 'rxjs';
import { AccountStats } from '../models/credit-application';
import { AnalyticsService } from '../services/analytics.service';
import { apiErrorMessage } from '../utils/api-error-message';

@Component({
  selector: 'app-analytics',
  imports: [CurrencyPipe, DatePipe],
  template: `
    <section class="panel" aria-labelledby="analytics-title">
      <h2 id="analytics-title">Analytics des comptes</h2>
      <p class="muted">Actualisation automatique toutes les 5 secondes.</p>
      @if (errorMessage) {
        <p class="error" role="alert">{{ errorMessage }}</p>
      } @else if (stats.length === 0) {
        <p class="empty">Aucune statistique disponible.</p>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Compte</th>
                <th>Opérations</th>
                <th>Total débit</th>
                <th>Total crédit</th>
                <th>Dernière mise à jour</th>
              </tr>
            </thead>
            <tbody>
              @for (account of stats; track account.accountId) {
                <tr>
                  <td><strong>{{ account.accountId }}</strong></td>
                  <td>{{ account.operationCount }}</td>
                  <td>{{ account.totalDebit | currency: 'EUR' }}</td>
                  <td>{{ account.totalCredit | currency: 'EUR' }}</td>
                  <td>{{ account.lastUpdated | date: 'short' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </section>
  `,
})
export class AnalyticsComponent implements OnInit {
  private readonly analyticsService = inject(AnalyticsService);
  private readonly destroyRef = inject(DestroyRef);

  stats: AccountStats[] = [];
  errorMessage = '';

  ngOnInit(): void {
    timer(0, 5000)
      .pipe(
        switchMap(() =>
          this.analyticsService.getStats().pipe(
            catchError((error: unknown) => {
              this.errorMessage = apiErrorMessage(error);
              return EMPTY;
            }),
          ),
        ),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((stats) => {
        this.stats = stats;
        this.errorMessage = '';
      });
  }
}
