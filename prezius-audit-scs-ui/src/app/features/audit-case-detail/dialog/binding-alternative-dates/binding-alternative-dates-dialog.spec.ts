import { DialogRef } from '@angular/cdk/dialog';
import { OverlayContainer } from '@angular/cdk/overlay';
import { DatePipe } from '@angular/common';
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
import { BindingAlternativeDatesDialog } from './binding-alternative-dates-dialog';
import { ProposeAuditDatesStore } from '../propose-audit-dates/propose-audit-dates.store';

describe(BindingAlternativeDatesDialog.name, () => {
  let fixture: ComponentFixture<BindingAlternativeDatesDialog>;
  let component: BindingAlternativeDatesDialog;
  let proposalsStore: InstanceType<typeof ProposeAuditDatesStore>;
  let dialogRef: { close: jest.Mock };
  let schedulingService: { proposeAuditDates: jest.Mock };
  let detailStore: {
    auditCaseId: ReturnType<typeof signal<string>>;
    detail: ReturnType<typeof signal<AuditCaseDetailDto | null>>;
    reload: jest.Mock;
  };
  const auditCaseId: string = '11111111-1111-4111-8111-111111111111';
  const requestedOn: Date = new Date(2026, 9, 18);
  const allowedEnd: Date = DateUtils.addCalendarDays(requestedOn, 60);
  const detail: AuditCaseDetailDto = {
    id: auditCaseId,
    status: AuditStatus.Planning,
    businessId: '270217-PMAC-00-123456',
    businessPartner: { id: 'bp-1', name: 'Goldschmelze AG' },
    legalBasis: LegalBasis.Emkg,
    auditOrigin: AuditOrigin.Manual,
    scheduling: {
      mode: SchedulingMode.BindingRequest,
      status: SchedulingStatus.AwaitingBpResponse,
      requestedAuditOn: DateUtils.formatLocalDate(requestedOn),
      allowedProposalEndOn: DateUtils.formatLocalDate(allowedEnd)
    }
  };

  const renderDialog = (): void => {
    fixture = TestBed.createComponent(BindingAlternativeDatesDialog);
    component = fixture.componentInstance;
    proposalsStore = fixture.debugElement.injector.get(ProposeAuditDatesStore);
    fixture.detectChanges();
  };

  const openCalendar = (field: string): HTMLElement => {
    const toggle: HTMLButtonElement = fixture.nativeElement.querySelector(
      `[data-test-id="binding-alternative-dates-${field}"] .datepicker-toggle`
    );
    toggle.click();
    fixture.detectChanges();
    jest.runOnlyPendingTimers();
    fixture.detectChanges();
    const calendar: HTMLElement | null = TestBed.inject(OverlayContainer)
      .getContainerElement()
      .querySelector('qd-calendar');
    if (!calendar) {
      throw new Error('Datepicker calendar did not open');
    }
    return calendar;
  };

  const calendarDay = (calendar: HTMLElement, day: number): HTMLTableCellElement => {
    const cell: HTMLTableCellElement | null = calendar.querySelector(`td.day[class~="${day}"]:not(.hidden)`);
    if (!cell) {
      throw new Error(`Calendar day ${day} is not visible`);
    }
    return cell;
  };

  const nextMonth = (calendar: HTMLElement): void => {
    const next: HTMLButtonElement | null = calendar.querySelector('.nav button:last-child');
    if (!next) {
      throw new Error('Calendar next-month button is missing');
    }
    next.click();
    fixture.detectChanges();
  };

  beforeEach(async () => {
    jest.useFakeTimers({ now: requestedOn });
    dialogRef = { close: jest.fn() };
    detailStore = {
      auditCaseId: signal(auditCaseId),
      detail: signal<AuditCaseDetailDto | null>(detail),
      reload: jest.fn()
    };
    schedulingService = { proposeAuditDates: jest.fn().mockReturnValue(of(undefined)) };
    await TestBed.configureTestingModule({
      imports: [BindingAlternativeDatesDialog, StoreModule.forRoot({}), TranslateModule.forRoot()],
      providers: [
        { provide: DialogRef, useValue: dialogRef },
        { provide: AuditCaseDetailStore, useValue: detailStore },
        { provide: AuditSchedulingService, useValue: schedulingService }
      ]
    })
      .overrideComponent(BindingAlternativeDatesDialog, {
        set: {
          imports: [DatePipe, QdFormModule, QdPageModule, ReactiveFormsModule, TranslateModule],
          schemas: [NO_ERRORS_SCHEMA]
        }
      })
      .compileComponents();
    TestBed.inject(TranslateService).setTranslation('de', de);
    TestBed.inject(TranslateService).use('de');
    renderDialog();
  });

  afterEach(() => {
    fixture.destroy();
    jest.useRealTimers();
  });

  it.each(Object.entries({ de, fr, it: itTranslations, en }))(
    'given%sLanguage_whenOpeningDialog_thenShowsLocalizedNoticeAndComputedBounds',
    (language: string, dictionary: Readonly<Record<string, string>>) => {
      TestBed.inject(TranslateService).setTranslation(language, dictionary);
      TestBed.inject(TranslateService).use(language);
      fixture.detectChanges();
      const banner: HTMLElement = fixture.nativeElement.querySelector(
        '[data-test-id="binding-alternative-dates-notice"]'
      );
      expect(banner.classList.contains('qd-page-info-banner-info')).toBe(true);
      expect(banner.querySelector('.message > span')?.textContent?.trim()).toBe(
        dictionary['i18n.detail.bindingAlternatives.notice']
      );
      expect(
        fixture.nativeElement.querySelector('[data-test-id="binding-alternative-dates-range"]').textContent.trim()
      ).toBe(
        dictionary['i18n.detail.bindingAlternatives.range']
          .replace('{{start}}', new DatePipe('en-US').transform(requestedOn, 'dd.MM.yyyy')!)
          .replace('{{end}}', new DatePipe('en-US').transform(allowedEnd, 'dd.MM.yyyy')!)
      );
    }
  );

  it('givenZeroDates_whenSubmitting_thenRequiresFirstOnly', () => {
    component['submit']();
    expect(component['firstControl'].invalid).toBe(true);
    expect(component['secondControl'].valid).toBe(true);
    expect(schedulingService.proposeAuditDates).not.toHaveBeenCalled();
  });

  it('givenBindingRequest_whenOpeningDialog_thenOffersAtMostThreeDatesAndBack', () => {
    expect(component['dateConfigs'].map(config => config.label?.i18n)).toEqual([
      'i18n.detail.bindingAlternatives.option1',
      'i18n.detail.bindingAlternatives.option2',
      'i18n.detail.bindingAlternatives.option3'
    ]);
    expect(fixture.nativeElement.querySelectorAll('qd-datepicker')).toHaveLength(3);
    const buttons: HTMLButtonElement[] = Array.from(fixture.nativeElement.querySelectorAll('qd-dialog-action button'));
    expect(buttons.map((button: HTMLButtonElement): string => button.textContent?.trim() ?? '')).toEqual([
      'Zurück',
      'Alternativtermin anfragen'
    ]);
  });

  it.each([1, 2, 3])('given%dDistinctDates_whenSubmitting_thenPostsOnceAndReloads', (count: number) => {
    const dates: Date[] = Array.from({ length: count }, (_: unknown, index: number): Date =>
      DateUtils.addCalendarDays(requestedOn, index)
    );
    component['firstControl'].setValue(dates[0]);
    if (count > 1) component['secondControl'].setValue(dates[1]);
    if (count > 2) component['thirdControl'].setValue(dates[2]);
    component['submit']();

    expect(schedulingService.proposeAuditDates).toHaveBeenCalledWith(auditCaseId, {
      proposedAuditDates: dates.map((date: Date): string => DateUtils.formatLocalDate(date))
    });
    expect(detailStore.reload).toHaveBeenCalledTimes(1);
    expect(dialogRef.close).toHaveBeenCalledWith('submitted');
  });

  it('givenInclusiveStartAndEnd_whenSelectingDates_thenAllowsBothAndDisablesOutside', () => {
    component['firstControl'].setValue(requestedOn);
    component['secondControl'].setValue(allowedEnd);
    expect(component['form'].valid).toBe(true);
    expect(component['dateConfigs'][0].disabledDates).toEqual([{ to: requestedOn }, { from: allowedEnd }]);
    component['firstControl'].setValue(DateUtils.addCalendarDays(requestedOn, -1));
    expect(component['firstControl'].hasError('outsideRange')).toBe(true);
    component['firstControl'].setValue(requestedOn);
    component['secondControl'].setValue(DateUtils.addCalendarDays(allowedEnd, 1));
    expect(component['secondControl'].hasError('outsideRange')).toBe(true);
  });

  it.each(['first', 'second', 'third'])(
    'givenInclusiveWindow_whenOpening%sCalendar_thenGreysOutOnlyDatesOutsideTheWindow',
    (field: string): void => {
      const october: HTMLElement = openCalendar(field);
      expect(calendarDay(october, 17).classList.contains('disabled')).toBe(true);
      expect(calendarDay(october, 18).classList.contains('disabled')).toBe(false);
      calendarDay(october, 18).click();
      fixture.detectChanges();
      expect(component['form'].get(field)?.value).toEqual(requestedOn);

      const december: HTMLElement = openCalendar(field);
      nextMonth(december);
      nextMonth(december);
      expect(calendarDay(december, 17).classList.contains('disabled')).toBe(false);
      expect(calendarDay(december, 18).classList.contains('disabled')).toBe(true);
      calendarDay(december, 17).click();
      fixture.detectChanges();
      expect(component['form'].get(field)?.value).toEqual(allowedEnd);
      expect(component['form'].get(field)?.valid).toBe(true);
    }
  );

  it.each<[string, boolean]>([
    ['17.10.2026', false],
    ['18.10.2026', true],
    ['17.12.2026', true],
    ['18.12.2026', false]
  ])('givenManualDate%s_whenEnteringFirstProposal_thenValidityIs%s', (value: string, valid: boolean): void => {
    const input: HTMLInputElement = fixture.nativeElement.querySelector(
      '[data-test-id="binding-alternative-dates-first"] input'
    );
    input.value = value;
    input.dispatchEvent(new Event('input', { bubbles: true }));
    fixture.detectChanges();
    expect(component['form'].valid).toBe(valid);
    if (!valid) {
      component['submit']();
      expect(schedulingService.proposeAuditDates).not.toHaveBeenCalled();
    }
  });

  it('givenPermitExpiryBound_whenOpeningCalendar_thenAllowsEndAndGreysOutFollowingDay', () => {
    fixture.destroy();
    detailStore.detail.set({
      ...detail,
      scheduling: { ...detail.scheduling!, allowedProposalEndOn: '2026-10-25' }
    });
    renderDialog();
    const calendar: HTMLElement = openCalendar('first');
    expect(calendarDay(calendar, 25).classList.contains('disabled')).toBe(false);
    expect(calendarDay(calendar, 26).classList.contains('disabled')).toBe(true);
    calendarDay(calendar, 25).click();
    fixture.detectChanges();
    expect(component['firstControl'].value).toEqual(new Date(2026, 9, 25));
    expect(component['form'].valid).toBe(true);
  });

  it('givenPermitExpiryBound_whenChoosingAfterEnd_thenRejectsDate', () => {
    fixture.destroy();
    const expiryBound: Date = DateUtils.addCalendarDays(requestedOn, 15);
    detailStore.detail.set({
      ...detail,
      scheduling: { ...detail.scheduling!, allowedProposalEndOn: DateUtils.formatLocalDate(expiryBound) }
    });
    renderDialog();
    component['firstControl'].setValue(expiryBound);
    expect(component['form'].valid).toBe(true);
    component['firstControl'].setValue(DateUtils.addCalendarDays(expiryBound, 1));
    expect(component['form'].invalid).toBe(true);
  });

  it('givenPastRequestedDate_whenSelectingDates_thenStartsAtToday', () => {
    fixture.destroy();
    detailStore.detail.set({
      ...detail,
      scheduling: {
        ...detail.scheduling!,
        requestedAuditOn: DateUtils.formatLocalDate(DateUtils.addCalendarDays(requestedOn, -15))
      }
    });
    renderDialog();
    component['firstControl'].setValue(DateUtils.addCalendarDays(DateUtils.startOfDay(new Date()), -1));
    expect(component['firstControl'].hasError('outsideRange')).toBe(true);
    component['firstControl'].setValue(DateUtils.startOfDay(new Date()));
    expect(component['form'].valid).toBe(true);
    const calendar: HTMLElement = openCalendar('first');
    expect(calendarDay(calendar, 17).classList.contains('disabled')).toBe(true);
    expect(calendarDay(calendar, 18).classList.contains('disabled')).toBe(false);
  });

  it('givenExpiredOrMissingWindow_whenOpeningDialog_thenDisablesSubmitAndShowsError', () => {
    fixture.destroy();
    detailStore.detail.set({
      ...detail,
      scheduling: {
        ...detail.scheduling!,
        allowedProposalEndOn: DateUtils.formatLocalDate(DateUtils.addCalendarDays(requestedOn, -1))
      }
    });
    renderDialog();
    component['firstControl'].setValue(requestedOn);
    component['submit']();
    fixture.detectChanges();
    expect(component['canPropose']).toBe(false);
    expect(fixture.nativeElement.querySelector('[data-test-id="binding-alternative-dates-empty-range"]')).toBeTruthy();
    expect(schedulingService.proposeAuditDates).not.toHaveBeenCalled();

    fixture.destroy();
    detailStore.detail.set({
      ...detail,
      scheduling: { ...detail.scheduling!, allowedProposalEndOn: undefined }
    });
    renderDialog();
    expect(component['canPropose']).toBe(false);
    expect(fixture.nativeElement.querySelector('[data-test-id="binding-alternative-dates-submit"]').disabled).toBe(
      true
    );
  });

  it('givenDuplicateDates_whenSubmitting_thenRejectsThem', () => {
    component['firstControl'].setValue(requestedOn);
    component['thirdControl'].setValue(requestedOn);
    component['submit']();
    fixture.detectChanges();
    expect(component['form'].hasError('duplicateDates')).toBe(true);
    expect(
      fixture.nativeElement.querySelector('[data-test-id="binding-alternative-dates-duplicate-error"]')
    ).toBeTruthy();
    expect(schedulingService.proposeAuditDates).not.toHaveBeenCalled();
  });

  it('givenServerConflict_whenSubmitting_thenKeepsSelectionsAndShowsError', () => {
    schedulingService.proposeAuditDates.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 409 })));
    component['firstControl'].setValue(requestedOn);
    component['submit']();
    fixture.detectChanges();
    expect(component['firstControl'].value).toEqual(requestedOn);
    expect(proposalsStore.error()?.status).toBe(409);
    expect(dialogRef.close).not.toHaveBeenCalled();
    expect(detailStore.reload).not.toHaveBeenCalled();
  });

  it('givenPendingRequest_whenSubmittingAgain_thenOnlyPostsOnce', () => {
    const response = new Subject<void>();
    schedulingService.proposeAuditDates.mockReturnValue(response);
    component['firstControl'].setValue(requestedOn);
    component['submit']();
    fixture.detectChanges();
    component['submit']();
    expect(schedulingService.proposeAuditDates).toHaveBeenCalledTimes(1);
    expect(fixture.nativeElement.querySelector('[data-test-id="binding-alternative-dates-submit"]').disabled).toBe(
      true
    );
    response.complete();
  });

  it('givenBack_whenLeavingDialog_thenDoesNotPost', () => {
    component['back']();
    expect(dialogRef.close).toHaveBeenCalledWith('back');
    expect(schedulingService.proposeAuditDates).not.toHaveBeenCalled();
  });
});
