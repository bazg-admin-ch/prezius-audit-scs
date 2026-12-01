import { DialogRef } from '@angular/cdk/dialog';
import { DatePipe, formatDate } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { NO_ERRORS_SCHEMA, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ReactiveFormsModule } from '@angular/forms';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { QdFormModule, QdPageModule } from '@quadrel-enterprise-ui/framework';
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
import { ProposeAuditDatesDialog } from './propose-audit-dates-dialog';
import { ProposeAuditDatesStore } from './propose-audit-dates.store';

describe(ProposeAuditDatesDialog.name, () => {
  let fixture: ComponentFixture<ProposeAuditDatesDialog>;
  let component: ProposeAuditDatesDialog;
  let proposalsStore: InstanceType<typeof ProposeAuditDatesStore>;
  let dialogRef: { close: jest.Mock };
  let schedulingService: { proposeAuditDates: jest.Mock };
  let detailStore: {
    auditCaseId: ReturnType<typeof signal<string>>;
    detail: ReturnType<typeof signal<AuditCaseDetailDto | null>>;
    reload: jest.Mock;
  };
  const auditCaseId: string = '11111111-1111-4111-8111-111111111111';
  const translations: Readonly<Record<string, Readonly<Record<string, string>>>> = { de, en, fr, it: itTranslations };
  const rangeStart: Date = DateUtils.addCalendarDays(DateUtils.startOfDay(new Date()), 10);
  const rangeEnd: Date = DateUtils.addCalendarDays(rangeStart, 7);
  const detail: AuditCaseDetailDto = {
    id: auditCaseId,
    status: AuditStatus.Planning,
    businessId: '270217-PMAC-00-123456',
    businessPartner: { id: 'bp-1', name: 'Goldschmelze AG' },
    legalBasis: LegalBasis.Emkg,
    auditOrigin: AuditOrigin.Manual,
    auditDuration: 2.5,
    scheduling: {
      mode: SchedulingMode.DateRange,
      status: SchedulingStatus.AwaitingBpResponse,
      requestedRangeStartOn: DateUtils.formatLocalDate(rangeStart),
      requestedRangeEndOn: DateUtils.formatLocalDate(rangeEnd)
    }
  };

  const renderDialog = (): void => {
    fixture = TestBed.createComponent(ProposeAuditDatesDialog);
    component = fixture.componentInstance;
    proposalsStore = fixture.debugElement.injector.get(ProposeAuditDatesStore);
    fixture.detectChanges();
  };

  const fillDates = (): void => {
    component['firstControl'].setValue(rangeStart);
    component['secondControl'].setValue(DateUtils.addCalendarDays(rangeStart, 2));
    component['thirdControl'].setValue(DateUtils.addCalendarDays(rangeStart, 5));
    fixture.detectChanges();
  };

  beforeEach(async () => {
    dialogRef = { close: jest.fn() };
    detailStore = {
      auditCaseId: signal(auditCaseId),
      detail: signal<AuditCaseDetailDto | null>(detail),
      reload: jest.fn()
    };
    schedulingService = { proposeAuditDates: jest.fn().mockReturnValue(of(undefined)) };
    await TestBed.configureTestingModule({
      imports: [ProposeAuditDatesDialog, StoreModule.forRoot({}), TranslateModule.forRoot()],
      providers: [
        { provide: DialogRef, useValue: dialogRef },
        { provide: AuditCaseDetailStore, useValue: detailStore },
        { provide: AuditSchedulingService, useValue: schedulingService }
      ]
    })
      .overrideComponent(ProposeAuditDatesDialog, {
        set: {
          imports: [DatePipe, QdFormModule, QdPageModule, ReactiveFormsModule, TranslateModule],
          schemas: [NO_ERRORS_SCHEMA]
        }
      })
      .compileComponents();
    const translate: TranslateService = TestBed.inject(TranslateService);
    translate.setTranslation('de', de);
    translate.use('de');
    renderDialog();
  });

  afterEach(() => fixture.destroy());

  it('givenDateRange_whenOpeningDialog_thenShowsExactAk53WarningWithDates', () => {
    const banner: HTMLElement = fixture.nativeElement.querySelector('[data-test-id="propose-audit-dates-notice"]');
    const start: string = formatDate(rangeStart, 'dd.MM.yyyy', 'en-US');
    const end: string = formatDate(rangeEnd, 'dd.MM.yyyy', 'en-US');

    expect(banner.classList.contains('qd-page-info-banner-warning')).toBe(true);
    expect(banner.querySelector('qd-icon.icon')).toBeTruthy();
    expect(component['infoBannerConfig']()).toEqual({
      state: 'warning',
      i18n: de['i18n.detail.proposeDates.notice'].replace('{{rangeStart}}', start).replace('{{rangeEnd}}', end)
    });
    expect(banner.querySelector('.message > span')?.textContent?.trim()).toBe(
      `Bitte geben Sie unten drei passende Terminvorschläge innerhalb des vorgegebenen Zeitraum vom ${start} bis ${end} an. Das Zentralamt der Edelmetallkontrolle wird ihnen umgehend einen Termin bestätigen.`
    );
  });

  it.each(Object.entries(translations))(
    'given%sLanguage_whenShowingDialog_thenRendersLocalizedWarningAndQuestion',
    (language: string, dictionary: Readonly<Record<string, string>>): void => {
      const translate: TranslateService = TestBed.inject(TranslateService);
      translate.setTranslation(language, dictionary);
      translate.use(language);
      fixture.detectChanges();

      const start: string = new DatePipe('en-US').transform(rangeStart, 'dd.MM.yyyy')!;
      const end: string = new DatePipe('en-US').transform(rangeEnd, 'dd.MM.yyyy')!;
      const banner: HTMLElement = fixture.nativeElement.querySelector('[data-test-id="propose-audit-dates-notice"]');
      const confirmation: HTMLElement = fixture.nativeElement.querySelector(
        '[data-test-id="propose-audit-dates-confirmation"]'
      );

      expect(banner.querySelector('.message > span')?.textContent?.trim()).toBe(
        dictionary['i18n.detail.proposeDates.notice'].replace('{{rangeStart}}', start).replace('{{rangeEnd}}', end)
      );
      expect(confirmation.textContent?.trim()).toBe(dictionary['i18n.detail.proposeDates.confirmation']);
    }
  );

  it('givenDateRange_whenOpeningDialog_thenShowsOptionLabelsAndQuestionBeforeActions', () => {
    const confirmation: HTMLElement = fixture.nativeElement.querySelector(
      '[data-test-id="propose-audit-dates-confirmation"]'
    );

    expect(component['dateConfigs'].map(config => config.label?.i18n)).toEqual([
      'i18n.detail.proposeDates.option1',
      'i18n.detail.proposeDates.option2',
      'i18n.detail.proposeDates.option3'
    ]);
    expect(confirmation.textContent?.trim()).toBe('Möchten sie die drei gewählten Optionen absenden?');
    expect(
      confirmation.compareDocumentPosition(
        fixture.nativeElement.querySelector('[data-test-id="propose-audit-dates-submit"]')
      ) & Node.DOCUMENT_POSITION_FOLLOWING
    ).toBeTruthy();
  });

  it('givenEmptyForm_whenSubmitting_thenRequiresAllThreeDates', () => {
    component['submit']();

    expect(component['form'].invalid).toBe(true);
    expect(fixture.nativeElement.querySelector('[data-test-id="propose-audit-dates-submit"]').disabled).toBe(true);
    expect(schedulingService.proposeAuditDates).not.toHaveBeenCalled();
    expect(fixture.nativeElement.querySelector('[data-test-id="propose-audit-dates-notice"]')).toBeTruthy();
  });

  it('givenRepeatedStartDate_whenSelectingOptions_thenRejectsDuplicates', () => {
    fillDates();
    component['thirdControl'].setValue(rangeStart);
    component['submit']();
    fixture.detectChanges();

    expect(component['form'].hasError('duplicateDates')).toBe(true);
    expect(fixture.nativeElement.querySelector('[data-test-id="propose-audit-dates-duplicate-error"]')).toBeTruthy();
    expect(schedulingService.proposeAuditDates).not.toHaveBeenCalled();
  });

  it('givenMultiDayAudit_whenSelectingRangeBoundary_thenShowsEndDatesAndOnlyAllowsFullAudit', () => {
    fillDates();
    component['thirdControl'].setValue(DateUtils.addCalendarDays(rangeEnd, -2));
    fixture.detectChanges();

    expect(component['form'].valid).toBe(true);
    const optionDates: readonly { start: Date; end: Date }[] = [
      { start: rangeStart, end: DateUtils.addCalendarDays(rangeStart, 2) },
      { start: DateUtils.addCalendarDays(rangeStart, 2), end: DateUtils.addCalendarDays(rangeStart, 4) },
      { start: DateUtils.addCalendarDays(rangeEnd, -2), end: rangeEnd }
    ];
    const options: NodeListOf<HTMLElement> = fixture.nativeElement.querySelectorAll('.date-option');
    expect(options).toHaveLength(3);
    for (const [index, option] of Array.from(options).entries()) {
      expect(option.querySelector('qd-datepicker')).toBeTruthy();
      expect(option.querySelector<HTMLInputElement>('input')?.value).toBe(
        new DatePipe('en-US').transform(optionDates[index].start, 'dd.MM.yyyy')
      );
      expect(option.querySelector('span[data-test-id$="-end"]')?.textContent?.trim()).toBe(
        `bis ${new DatePipe('en-US').transform(optionDates[index].end, 'dd.MM.yyyy')}`
      );
    }
    component['thirdControl'].setValue(DateUtils.addCalendarDays(rangeEnd, -1));
    fixture.detectChanges();
    expect(component['thirdControl'].hasError('outsideRange')).toBe(true);
    expect(component['form'].invalid).toBe(true);
    expect(fixture.nativeElement.querySelector('[data-test-id="propose-audit-dates-submit"]').disabled).toBe(true);
  });

  it('givenPastAndBeforeRangeDates_whenChoosingStart_thenRejectsBoth', () => {
    component['firstControl'].setValue(DateUtils.addCalendarDays(DateUtils.startOfDay(new Date()), -1));
    expect(component['firstControl'].hasError('outsideRange')).toBe(true);
    component['firstControl'].setValue(DateUtils.addCalendarDays(rangeStart, -1));
    expect(component['firstControl'].hasError('outsideRange')).toBe(true);
    component['firstControl'].setValue(rangeStart);
    expect(component['firstControl'].valid).toBe(true);
  });

  it('givenHalfDayAudit_whenSelectingDates_thenDoesNotDisplayExtraEndDate', () => {
    fixture.destroy();
    detailStore.detail.set({ ...detail, auditDuration: 0.5 });
    renderDialog();
    component['firstControl'].setValue(rangeStart);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[data-test-id="propose-audit-dates-first-end"]')).toBeNull();
    component['thirdControl'].setValue(rangeEnd);
    expect(component['thirdControl'].valid).toBe(true);
  });

  it('givenThreeValidDates_whenSubmitting_thenPostsISOCalendarDatesAndCloses', () => {
    fillDates();
    component['submit']();

    expect(schedulingService.proposeAuditDates).toHaveBeenCalledWith(auditCaseId, {
      proposedAuditDates: [
        DateUtils.formatLocalDate(rangeStart),
        DateUtils.formatLocalDate(DateUtils.addCalendarDays(rangeStart, 2)),
        DateUtils.formatLocalDate(DateUtils.addCalendarDays(rangeStart, 5))
      ]
    });
    expect(detailStore.reload).toHaveBeenCalledTimes(1);
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('givenRejectedProposal_whenSubmitting_thenKeepsInputsAndShowsError', () => {
    schedulingService.proposeAuditDates.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 409 })));
    fillDates();
    component['submit']();
    fixture.detectChanges();

    expect(dialogRef.close).not.toHaveBeenCalled();
    expect(component['firstControl'].value).toEqual(rangeStart);
    expect(proposalsStore.error()?.status).toBe(409);
    expect(fixture.nativeElement.querySelector('[data-test-id="propose-audit-dates-error"]')).toBeTruthy();
  });

  it('givenPendingProposal_whenSubmittingAgain_thenPreventsDuplicateRequests', () => {
    const response = new Subject<void>();
    schedulingService.proposeAuditDates.mockReturnValue(response);
    fillDates();
    component['submit']();
    fixture.detectChanges();
    component['submit']();

    expect(proposalsStore.pending()).toBe(true);
    expect(fixture.nativeElement.querySelector('[data-test-id="propose-audit-dates-submit"]').disabled).toBe(true);
    expect(schedulingService.proposeAuditDates).toHaveBeenCalledTimes(1);
    response.complete();
  });

  it('givenBindingRequest_whenSubmitting_thenDoesNotSendDateRangeProposal', () => {
    fixture.destroy();
    detailStore.detail.set({
      ...detail,
      scheduling: { mode: SchedulingMode.BindingRequest, status: SchedulingStatus.AwaitingBpResponse }
    });
    renderDialog();
    fillDates();
    component['submit']();

    expect(component['canPropose']).toBe(false);
    expect(schedulingService.proposeAuditDates).not.toHaveBeenCalled();
  });

  it('givenCancel_whenClosingDialog_thenDoesNotPost', () => {
    component['cancel']();
    expect(schedulingService.proposeAuditDates).not.toHaveBeenCalled();
    expect(dialogRef.close).toHaveBeenCalledWith(false);
  });
});
