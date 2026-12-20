import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { CreditApplication, TelegramBindCode } from '../models/credit-application';
import { CreditService } from '../services/credit.service';
import { apiErrorMessage } from '../utils/api-error-message';

@Component({
  selector: 'app-client-page',
  imports: [CurrencyPipe, DatePipe, ReactiveFormsModule],
  templateUrl: './client-page.component.html',
})
export class ClientPageComponent implements OnInit {
  private readonly creditService = inject(CreditService);

  readonly applicationForm = new FormGroup({
    amount: new FormControl(0, { nonNullable: true, validators: [Validators.required, Validators.min(1)] }),
    durationMonths: new FormControl(12, {
      nonNullable: true,
      validators: [Validators.required, Validators.min(1), Validators.max(360)],
    }),
  });

  applications: CreditApplication[] = [];
  createdApplication: CreditApplication | null = null;
  bindCode: TelegramBindCode | null = null;
  loadingApplications = false;
  submittingApplication = false;
  loadingCode = false;
  errorMessage = '';

  ngOnInit(): void {
    this.loadApplications();
  }

  submitApplication(): void {
    if (this.applicationForm.invalid || this.submittingApplication) {
      this.applicationForm.markAllAsTouched();
      return;
    }

    const { amount, durationMonths } = this.applicationForm.getRawValue();
    if (!window.confirm(`Confirmer votre demande de crédit de ${amount.toLocaleString('fr-FR')} ?`)) {
      return;
    }

    this.errorMessage = '';
    this.submittingApplication = true;
    this.creditService.createApplication(amount, durationMonths).subscribe({
      next: (application) => {
        this.createdApplication = application;
        this.submittingApplication = false;
        this.loadApplications();
      },
      error: (error: unknown) => {
        this.errorMessage = apiErrorMessage(error);
        this.submittingApplication = false;
      },
    });
  }

  requestBindCode(): void {
    this.errorMessage = '';
    this.loadingCode = true;
    this.creditService.createTelegramBindCode().subscribe({
      next: (code) => {
        this.bindCode = code;
        this.loadingCode = false;
      },
      error: (error: unknown) => {
        this.errorMessage = apiErrorMessage(error);
        this.loadingCode = false;
      },
    });
  }

  statusClass(status: string): string {
    return status.toLowerCase();
  }

  private loadApplications(): void {
    this.loadingApplications = true;
    this.creditService.myApplications().subscribe({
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
}
