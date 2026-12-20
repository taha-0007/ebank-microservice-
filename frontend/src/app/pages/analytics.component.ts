import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, catchError, switchMap, timer } from 'rxjs';
import { AccountStats } from '../models/credit-application';
import { AnalyticsService } from '../services/analytics.service';
import { apiErrorMessage } from '../utils/api-error-message';

@Component({
  selector: 'app-analytics',
  imports: [CurrencyPipe, DatePipe],
  templateUrl: './analytics.component.html',
})
export class AnalyticsComponent implements OnInit {
  private readonly analyticsService = inject(AnalyticsService);
  private readonly destroyRef = inject(DestroyRef);

  readonly stats = signal<AccountStats[]>([]);
  readonly hasLoadedStats = signal(false);
  readonly errorMessage = signal('');

  ngOnInit(): void {
    timer(0, 5000)
      .pipe(
        switchMap(() =>
          this.analyticsService.getStats().pipe(
            catchError((error: unknown) => {
              this.errorMessage.set(apiErrorMessage(error));
              return EMPTY;
            }),
          ),
        ),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((response) => {
        const activeAccounts = response
          .filter((account) => account.operationCount >= 1)
          .sort((left, right) =>
            right.operationCount - left.operationCount || right.totalCredit - left.totalCredit,
          );
        this.stats.set(activeAccounts);
        this.hasLoadedStats.set(true);
        this.errorMessage.set('');
      });
  }
}
