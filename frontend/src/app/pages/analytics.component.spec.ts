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

describe('AnalyticsComponent', () => {
  afterEach(() => {
    TestBed.resetTestingModule();
  });

  it('renders the raw stats array and refreshes it every five seconds', fakeAsync(() => {
    let requestCount = 0;
    const getStats = jasmine.createSpy('getStats').and.callFake(() =>
      of([requestCount++ === 0 ? firstAccount : { ...firstAccount, accountId: 'account-2' }]),
    );
    TestBed.configureTestingModule({
      imports: [AnalyticsComponent],
      providers: [{ provide: AnalyticsService, useValue: { getStats } }],
    });

    const fixture = TestBed.createComponent(AnalyticsComponent);
    fixture.detectChanges();
    tick(0);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('account-1');
    expect(fixture.nativeElement.textContent).toContain('2');
    expect(fixture.nativeElement.textContent).toContain('10');
    expect(fixture.nativeElement.textContent).toContain('50');

    tick(5000);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('account-2');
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
