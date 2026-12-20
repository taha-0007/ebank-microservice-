import { HttpErrorResponse } from '@angular/common/http';
import { TestBed, discardPeriodicTasks, fakeAsync, tick } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { AccountStats } from '../models/credit-application';
import { AnalyticsService } from '../services/analytics.service';
import { AnalyticsComponent } from './analytics.component';

const firstAccount: AccountStats = {
  accountId: 'account-1',
  operationCount: 2,
  totalDebit: 10,
  totalCredit: 50,
  lastUpdated: '2026-12-20T20:00:00',
};
const secondAccount: AccountStats = {
  ...firstAccount,
  accountId: 'account-2',
  operationCount: 5,
  totalCredit: 40,
};
const thirdAccount: AccountStats = {
  ...firstAccount,
  accountId: 'account-3',
  operationCount: 5,
  totalCredit: 70,
};

describe('AnalyticsComponent', () => {
  afterEach(() => {
    TestBed.resetTestingModule();
  });

  it('renders the raw stats array and refreshes it every five seconds', fakeAsync(() => {
    let requestCount = 0;
    const getStats = jasmine.createSpy('getStats').and.callFake(() =>
      of(
        requestCount++ === 0
          ? [firstAccount, secondAccount, thirdAccount]
          : [{ ...firstAccount, accountId: 'account-4', operationCount: 8 }],
      ),
    );
    TestBed.configureTestingModule({
      imports: [AnalyticsComponent],
      providers: [{ provide: AnalyticsService, useValue: { getStats } }],
    });

    const fixture = TestBed.createComponent(AnalyticsComponent);
    fixture.detectChanges();
    tick(0);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Compte le plus actif : account-3 (5 opérations)');
    const table = fixture.nativeElement as HTMLElement;
    const initialRows = Array.from(table.querySelectorAll('tbody tr'));
    expect(initialRows.map((row) => row.textContent)).toEqual([
      jasmine.stringMatching(/account-3/),
      jasmine.stringMatching(/account-2/),
      jasmine.stringMatching(/account-1/),
    ]);
    expect(initialRows[0].textContent).toContain('Top');
    expect(fixture.nativeElement.textContent).toContain('2');
    expect(fixture.nativeElement.textContent).toContain('10');
    expect(fixture.nativeElement.textContent).toContain('50');

    tick(5000);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Compte le plus actif : account-4 (8 opérations)');
    expect(getStats).toHaveBeenCalledTimes(2);
    fixture.destroy();
    discardPeriodicTasks();
  }));

  it('shows a dedicated empty-state message for an empty response', fakeAsync(() => {
    const getStats = jasmine.createSpy('getStats').and.returnValue(of([]));
    TestBed.configureTestingModule({
      imports: [AnalyticsComponent],
      providers: [{ provide: AnalyticsService, useValue: { getStats } }],
    });

    const fixture = TestBed.createComponent(AnalyticsComponent);
    fixture.detectChanges();
    tick(0);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Aucune opération traitée pour le moment.');
    fixture.destroy();
    discardPeriodicTasks();
  }));

  it('shows an HTTP error separately from the empty state', fakeAsync(() => {
    const getStats = jasmine
      .createSpy('getStats')
      .and.returnValue(throwError(() => new HttpErrorResponse({ status: 503 })));
    TestBed.configureTestingModule({
      imports: [AnalyticsComponent],
      providers: [{ provide: AnalyticsService, useValue: { getStats } }],
    });

    const fixture = TestBed.createComponent(AnalyticsComponent);
    fixture.detectChanges();
    tick(0);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('HTTP 503');
    expect(fixture.nativeElement.textContent).not.toContain('Aucune opération traitée');
    fixture.destroy();
    discardPeriodicTasks();
  }));
});
