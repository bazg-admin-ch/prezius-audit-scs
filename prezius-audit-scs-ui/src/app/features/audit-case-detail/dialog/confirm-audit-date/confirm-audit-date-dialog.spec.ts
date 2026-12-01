import { DialogRef } from '@angular/cdk/dialog';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { NO_ERRORS_SCHEMA, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { StoreModule } from '@ngrx/store';
import { of, Subject, throwError } from 'rxjs';
import de from '../../../../../assets/i18n/de.json';
import en from '../../../../../assets/i18n/en.json';
import fr from '../../../../../assets/i18n/fr.json';
import itTranslations from '../../../../../assets/i18n/it.json';
import {
  AuditCaseDetailDto,
  AuditOrigin,
  AuditSchedulingService,
  AuditStatus,
  LegalBasis,
  SchedulingMode,
  SchedulingStatus
} from '../../../../modules/openapi';
import { DateUtils } from '../../../../shared/utils/date-utils';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { ConfirmAuditDateDialog } from './confirm-audit-date-dialog';
import { ConfirmAuditDateStore } from './confirm-audit-date.store';

describe(ConfirmAuditDateDialog.name, () => {
  let fixture: ComponentFixture<ConfirmAuditDateDialog>;
  let component: ConfirmAuditDateDialog;
  let store: InstanceType<typeof ConfirmAuditDateStore>;
  let dialogRef: { close: jest.Mock };
  let schedulingService: { confirmAuditDate: jest.Mock };
  let detailStore: {
    auditCaseId: ReturnType<typeof signal<string>>;
    detail: ReturnType<typeof signal<AuditCaseDetailDto | null>>;
    reload: jest.Mock;
  };
  const auditCaseId: string = '11111111-1111-4111-8111-111111111111';
  const today: string = DateUtils.formatLocalDate(DateUtils.startOfDay(new Date()));
  const yesterday: string = DateUtils.formatLocalDate(DateUtils.addCalendarDays(new Date(), -1));
  const tomorrow: string = DateUtils.formatLocalDate(DateUtils.addCalendarDays(new Date(), 1));
  const later: string = DateUtils.formatLocalDate(DateUtils.addCalendarDays(new Date(), 10));
  const detail: AuditCaseDetailDto = {
    id: auditCaseId,
    status: AuditStatus.Planning,
    businessId: '270217-PMAC-00-123456',
    businessPartner: { id: 'bp-1', name: 'Goldschmelze AG' },
    legalBasis: LegalBasis.Emkg,
    auditOrigin: AuditOrigin.Manual,
    scheduling: {
      mode: SchedulingMode.DateRange,
      status: SchedulingStatus.AwaitingEmkConfirmation,
      proposedAuditDates: [yesterday, today, tomorrow]
    }
  };

  const radios = (): HTMLInputElement[] =>
    Array.from(fixture.nativeElement.querySelectorAll('[data-test-id="confirm-audit-date-option"]'));
  const submitButton = (): HTMLButtonElement =>
    fixture.nativeElement.querySelector('[data-test-id="confirm-audit-date-submit"]');

  const openDialog = (dates: string[] = [yesterday, today, tomorrow]): void => {
    detailStore.detail.set({
      ...detail,
      scheduling: { ...detail.scheduling!, proposedAuditDates: dates }
    });
    fixture = TestBed.createComponent(ConfirmAuditDateDialog);
    component = fixture.componentInstance;
    store = fixture.debugElement.injector.get(ConfirmAuditDateStore);
    fixture.detectChanges();
  };

  beforeEach(async () => {
    dialogRef = { close: jest.fn() };
    detailStore = {
      auditCaseId: signal(auditCaseId),
      detail: signal<AuditCaseDetailDto | null>(detail),
      reload: jest.fn()
    };
    schedulingService = { confirmAuditDate: jest.fn().mockReturnValue(of(undefined)) };
    await TestBed.configureTestingModule({
      imports: [ConfirmAuditDateDialog, StoreModule.forRoot({}), TranslateModule.forRoot()],
      providers: [
        { provide: DialogRef, useValue: dialogRef },
        { provide: AuditCaseDetailStore, useValue: detailStore },
        { provide: AuditSchedulingService, useValue: schedulingService }
      ]
    })
      .overrideComponent(ConfirmAuditDateDialog, {
        set: { imports: [DatePipe, TranslateModule], schemas: [NO_ERRORS_SCHEMA] }
      })
      .compileComponents();
    const translations: TranslateService = TestBed.inject(TranslateService);
    translations.setTranslation('de', de);
    translations.use('de');
  });

  afterEach(() => fixture?.destroy());

  it.each(Object.entries({ de, fr, it: itTranslations, en }))(
    'given%sLanguage_whenOpeningDialog_thenShowsTranslatedQuestionAndActions',
    (language: string, dictionary: Readonly<Record<string, string>>) => {
      const translations: TranslateService = TestBed.inject(TranslateService);
      translations.setTranslation(language, dictionary);
      translations.use(language);
      openDialog([today]);

      expect(
        fixture.nativeElement.querySelector('[data-test-id="confirm-audit-date-question"]').textContent.trim()
      ).toBe(dictionary['i18n.detail.confirmDate.question']);
      const actions: HTMLButtonElement[] = Array.from(
        fixture.nativeElement.querySelectorAll('qd-dialog-action button')
      );
      expect(actions.map((button: HTMLButtonElement): string => button.textContent?.trim() ?? '')).toEqual([
        dictionary['i18n.detail.confirmDate.cancel'],
        dictionary['i18n.detail.confirmDate.submit']
      ]);
      expect(fixture.nativeElement.querySelector('[role="radiogroup"]').getAttribute('aria-label')).toBe(
        dictionary['i18n.detail.confirmDate.title']
      );
    }
  );

  it('givenThreeProposals_whenOpeningDialog_thenShowsPastDisabledAndTodayAndFutureEnabled', () => {
    openDialog();
    expect(radios().map((radio: HTMLInputElement): string => radio.value)).toEqual([yesterday, today, tomorrow]);
    expect(radios().map((radio: HTMLInputElement): string => radio.parentElement?.textContent?.trim() ?? '')).toEqual(
      [yesterday, today, tomorrow].map((date: string): string => date.split('-').reverse().join('.'))
    );
    expect(radios().map((radio: HTMLInputElement): boolean => radio.disabled)).toEqual([true, false, false]);
    expect(submitButton().disabled).toBe(true);

    radios()[0].click();
    component['selectDate'](yesterday);
    fixture.detectChanges();
    expect(submitButton().disabled).toBe(true);
    expect(schedulingService.confirmAuditDate).not.toHaveBeenCalled();
  });

  it('givenGermanLanguage_whenOpeningDialog_thenUsesExactEmkWording', () => {
    openDialog([today]);
    expect(fixture.nativeElement.querySelector('[role="radiogroup"]').getAttribute('aria-label')).toBe(
      'Termin bestätigen'
    );
    expect(fixture.nativeElement.querySelector('[data-test-id="confirm-audit-date-question"]').textContent.trim()).toBe(
      'Termin bestätigen?'
    );
    expect(fixture.nativeElement.querySelector('[data-test-id="confirm-audit-date-cancel"]').textContent.trim()).toBe(
      'Abbrechen'
    );
    expect(submitButton().textContent?.trim()).toBe('Bestätigen');
  });

  it('givenOneBindingProposalToday_whenSelectingAndConfirming_thenClosesAndReloads', () => {
    openDialog([today]);
    expect(radios()).toHaveLength(1);
    expect(radios()[0].disabled).toBe(false);
    radios()[0].click();
    fixture.detectChanges();
    expect(submitButton().disabled).toBe(false);

    submitButton().click();
    expect(schedulingService.confirmAuditDate).toHaveBeenCalledWith(auditCaseId, { auditOn: today });
    expect(detailStore.reload).toHaveBeenCalledTimes(1);
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('givenThreeProposals_whenSelectingFuture_thenSubmitsExactlyThatDate', () => {
    openDialog();
    radios()[2].click();
    fixture.detectChanges();
    submitButton().click();
    expect(schedulingService.confirmAuditDate).toHaveBeenCalledWith(auditCaseId, { auditOn: tomorrow });
  });

  it('givenOnlyExpiredOrInvalidProposals_whenOpeningDialog_thenNothingCanBeConfirmed', () => {
    openDialog([yesterday, 'not-a-date']);
    expect(radios().map((radio: HTMLInputElement): boolean => radio.disabled)).toEqual([true, true]);
    expect(submitButton().disabled).toBe(true);
    component['confirm']();
    expect(schedulingService.confirmAuditDate).not.toHaveBeenCalled();
  });

  it('givenSelection_whenCanceling_thenClosesWithoutRequest', () => {
    openDialog([later]);
    radios()[0].click();
    fixture.nativeElement.querySelector('[data-test-id="confirm-audit-date-cancel"]').click();
    expect(dialogRef.close).toHaveBeenCalledWith(false);
    expect(schedulingService.confirmAuditDate).not.toHaveBeenCalled();
  });

  it('givenPendingRequest_whenConfirmingAgain_thenDisablesOptionsAndActionsAndPreventsDuplicates', () => {
    openDialog([tomorrow]);
    const response: Subject<void> = new Subject<void>();
    schedulingService.confirmAuditDate.mockReturnValue(response);
    radios()[0].click();
    fixture.detectChanges();
    submitButton().click();
    fixture.detectChanges();
    expect(radios()[0].disabled).toBe(true);
    expect(submitButton().disabled).toBe(true);
    expect(fixture.nativeElement.querySelector('[data-test-id="confirm-audit-date-cancel"]').disabled).toBe(true);
    component['confirm']();
    component['cancel']();
    expect(schedulingService.confirmAuditDate).toHaveBeenCalledTimes(1);
    expect(dialogRef.close).not.toHaveBeenCalled();
    response.next();
    response.complete();
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('givenServerError_whenConfirming_thenKeepsDialogOpenAndShowsErrorAndAllowsRetry', () => {
    openDialog([tomorrow]);
    schedulingService.confirmAuditDate.mockReturnValueOnce(throwError(() => new HttpErrorResponse({ status: 409 })));
    radios()[0].click();
    fixture.detectChanges();
    submitButton().click();
    fixture.detectChanges();
    expect(store.error()?.status).toBe(409);
    expect(fixture.nativeElement.querySelector('[data-test-id="confirm-audit-date-error"]').textContent).toContain(
      de['i18n.detail.confirmDate.error']
    );
    expect(dialogRef.close).not.toHaveBeenCalled();
    expect(detailStore.reload).not.toHaveBeenCalled();
    submitButton().click();
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });
});
