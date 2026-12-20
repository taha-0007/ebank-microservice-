import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import {
  CreditApplication,
  CreditDashboard,
  CreditStatus,
} from '../models/credit-application';
import { CreditService } from '../services/credit.service';
import { apiErrorMessage } from '../utils/api-error-message';
import { AnalyticsComponent } from './analytics.component';

@Component({
  selector: 'app-advisor-page',
  imports: [AnalyticsComponent, CurrencyPipe, DatePipe, DecimalPipe, ReactiveFormsModule],
  templateUrl: './advisor-page.component.html',
})
export class AdvisorPageComponent implements OnInit {
  private readonly creditService = inject(CreditService);

  readonly periodForm = new FormGroup({
    from: new FormControl('', { nonNullable: true }),
    to: new FormControl('', { nonNullable: true }),
  });

  applications: CreditApplication[] = [];
  dashboard: CreditDashboard | null = null;
  rejectionReasons: Record<number, string> = {};
  loadingApplications = false;
  errorMessage = '';

  ngOnInit(): void {
    this.loadApplications();
    this.loadDashboard();
  }

  applyPeriod(): void {
    const { from, to } = this.periodForm.getRawValue();
    if (from && to && from > to) {
      this.errorMessage = 'La date de début doit précéder ou être égale à la date de fin.';
      return;
    }
    this.errorMessage = '';
    this.loadDashboard();
  }

  decide(application: CreditApplication, status: Exclude<CreditStatus, 'PENDING'>): void {
    const rejectionReason = (this.rejectionReasons[application.id] ?? '').trim();
    if (status === 'REJECTED' && !rejectionReason) {
      this.errorMessage = `Indiquez un motif avant de refuser la demande ${application.reference}.`;
      return;
    }

    const action = status === 'ACCEPTED' ? 'accepter' : 'refuser';
    if (!window.confirm(`Confirmer la décision : ${action} ${application.reference} ?`)) {
      return;
    }

    this.errorMessage = '';
    this.creditService.decideApplication(
      application.id,
      status,
      status === 'REJECTED' ? rejectionReason : null,
    ).subscribe({
      next: () => {
        this.loadApplications();
        this.loadDashboard();
      },
      error: (error: unknown) => {
        this.errorMessage = apiErrorMessage(error);
      },
    });
  }

  statusClass(status: string): string {
    return status.toLowerCase();
  }

  setRejectionReason(applicationId: number, event: Event): void {
    if (event.target instanceof HTMLTextAreaElement) {
      this.rejectionReasons[applicationId] = event.target.value;
    }
  }

  private loadApplications(): void {
    this.loadingApplications = true;
    this.creditService.advisorApplications().subscribe({
      next: (applications) => {
        this.applications = applications;
        this.loadingApplications = false;
      },
      error: (error: unknown) => {
        this.errorMessage = apiErrorMessage(error);
        this.loadingApplications = false;
      },
    });
  }

  private loadDashboard(): void {
    const { from, to } = this.periodForm.getRawValue();
    this.creditService.advisorDashboard(from, to).subscribe({
      next: (dashboard) => {
        this.dashboard = dashboard;
      },
      error: (error: unknown) => {
        this.errorMessage = apiErrorMessage(error);
      },
    });
  }
}
