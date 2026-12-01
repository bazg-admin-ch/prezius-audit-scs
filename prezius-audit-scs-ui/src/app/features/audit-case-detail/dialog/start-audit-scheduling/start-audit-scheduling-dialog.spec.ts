import { DialogRef } from '@angular/cdk/dialog';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { NO_ERRORS_SCHEMA, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ReactiveFormsModule } from '@angular/forms';
import { TranslateModule } from '@ngx-translate/core';
import { QdFormModule } from '@quadrel-enterprise-ui/framework';
import { of, Subject, throwError } from 'rxjs';
import {
  AuditSchedulingService,
  AuditCaseDetailDto,
  AuditOrigin,
  AuditStatus,
  LegalBasis,
  SchedulingMode,
  SchedulingStatus,
  StartAuditSchedulingRequestDto
} from '../../../../modules/openapi';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { StartAuditSchedulingDialog } from './start-audit-scheduling-dialog';
import { StartAuditSchedulingStore } from './start-audit-scheduling.store';

describe(StartAuditSchedulingDialog.name, () => {
  let component: StartAuditSchedulingDialog;
  let fixture: ComponentFixture<StartAuditSchedulingDialog>;
  let dialogRef: { close: jest.Mock };
  let schedulingService: { startAuditScheduling: jest.Mock };
  let schedulingStore: InstanceType<typeof StartAuditSchedulingStore>;
  let store: {
    auditCaseId: ReturnType<typeof signal<string>>;
    detail: ReturnType<typeof signal<AuditCaseDetailDto | null>>;
    reload: jest.Mock;
  };

  const auditCaseId: string = '11111111-1111-4111-8111-111111111111';

  const createDetail = (): AuditCaseDetailDto => ({
    id: auditCaseId,
    status: AuditStatus.Planning,
    businessId: '270217-PMAC-00-123456',
    businessPartner: {
      id: 'bp-1',
      name: 'Goldschmelze AG'
    },
    legalBasis: LegalBasis.Emkg,
    auditOrigin: AuditOrigin.Manual
  });

  const renderDialog = (): void => {
    fixture = TestBed.createComponent(StartAuditSchedulingDialog);
    component = fixture.componentInstance;
    schedulingStore = fixture.debugElement.injector.get(StartAuditSchedulingStore);
    fixture.detectChanges();
  };

  beforeEach(async () => {
    dialogRef = { close: jest.fn() };
    store = {
      auditCaseId: signal(auditCaseId),
      detail: signal<AuditCaseDetailDto | null>(createDetail()),
      reload: jest.fn()
    };
    schedulingService = { startAuditScheduling: jest.fn().mockReturnValue(of(undefined)) };

    await TestBed.configureTestingModule({
      imports: [StartAuditSchedulingDialog, TranslateModule.forRoot()],
      providers: [
        { provide: DialogRef, useValue: dialogRef },
        { provide: AuditCaseDetailStore, useValue: store },
        { provide: AuditSchedulingService, useValue: schedulingService }
      ]
    })
      .overrideComponent(StartAuditSchedulingDialog, {
        set: {
          imports: [DatePipe, QdFormModule, ReactiveFormsModule, TranslateModule],
          schemas: [NO_ERRORS_SCHEMA]
        }
      })
      .compileComponents();

    renderDialog();
  });

  afterEach(() => {
    fixture.destroy();
  });

  it('offers both scheduling modes and audit durations in half-day steps', () => {
    expect(component['modeOptions'].map(option => option.value)).toEqual([
      SchedulingMode.DateRange,
      SchedulingMode.BindingRequest
    ]);
    expect(component['durationOptions'].map(option => option.value)).toEqual([
      '0.5',
      '1.0',
      '1.5',
      '2.0',
      '2.5',
      '3.0',
      '3.5',
      '4.0',
      '4.5',
      '5.0'
    ]);
    expect(
      fixture.nativeElement.querySelector('qd-dropdown[data-test-id="start-audit-scheduling-duration"]')
    ).toBeTruthy();
    expect(
      fixture.nativeElement.querySelector('qd-input[data-test-id="start-audit-scheduling-duration-input"]')
    ).toBeNull();
    expect(component['durationInputConfig']).toMatchObject({ inputType: 'number', step: 0.5 });
    expect(fixture.nativeElement.querySelector('[data-test-id="start-audit-scheduling-info-banner"]')).toBeTruthy();
    expect(component['form'].invalid).toBe(true);
  });

  it('requires a 14-calendar-day date range and allows exactly 14 days inclusive', () => {
    const today: Date = startOfToday();
    component['rangeStartControl'].setValue(today);
    component['rangeEndControl'].setValue(addCalendarDays(today, 12));
    component['messageControl'].setValue('Please propose three dates.');
    fixture.detectChanges();

    expect(component['rangeEndDateConfig'].disabledDates).toEqual([{ to: addCalendarDays(today, 13) }]);
    expect(component['rangeEndControl'].hasError('minimumRange')).toBe(true);
    expect(component['form'].invalid).toBe(true);

    component['rangeEndControl'].setValue(addCalendarDays(today, 13));
    fixture.detectChanges();

    expect(component['rangeEndControl'].valid).toBe(true);
    expect(component['form'].valid).toBe(true);
  });

  it('givenToday_whenChoosingDates_thenDisablesYesterdayAndAllowsTodayInBothModes', () => {
    const today: Date = startOfToday();
    const yesterday: Date = addCalendarDays(today, -1);

    expect(component['rangeStartDateConfig'].disabledDates).toEqual([{ to: today }]);
    expect(component['bindingDateConfig'].disabledDates).toEqual([{ to: today }]);
    component['rangeStartControl'].setValue(yesterday);
    expect(component['rangeStartControl'].invalid).toBe(true);
    component['rangeStartControl'].setValue(today);
    expect(component['rangeStartControl'].valid).toBe(true);

    component['modeControl'].setValue(SchedulingMode.BindingRequest);
    component['bindingDateControl'].setValue(yesterday);
    expect(component['bindingDateControl'].invalid).toBe(true);
    component['bindingDateControl'].setValue(today);
    expect(component['bindingDateControl'].valid).toBe(true);
  });

  it('givenStartNearMonthEnd_whenChoosingRangeEnd_thenUsesFourteenthInclusiveCalendarDay', () => {
    const startDate: Date = new Date(startOfToday().getFullYear() + 1, 0, 29);
    const minimumEndDate: Date = addCalendarDays(startDate, 13);
    component['rangeStartControl'].setValue(startDate);

    expect(component['rangeEndDateConfig'].disabledDates).toEqual([{ to: minimumEndDate }]);
    component['rangeEndControl'].setValue(addCalendarDays(minimumEndDate, -1));
    expect(component['rangeEndControl'].hasError('minimumRange')).toBe(true);
    component['rangeEndControl'].setValue(minimumEndDate);
    expect(component['rangeEndControl'].valid).toBe(true);
  });

  it('rejects past dates, blank messages and messages longer than 1000 characters', () => {
    const today: Date = startOfToday();
    component['rangeStartControl'].setValue(addCalendarDays(today, -1));
    component['rangeEndControl'].setValue(addCalendarDays(today, 12));
    component['messageControl'].setValue('Please propose three dates.');

    expect(component['rangeStartControl'].invalid).toBe(true);

    component['rangeStartControl'].setValue(today);
    component['rangeEndControl'].setValue(addCalendarDays(today, 13));
    component['messageControl'].setValue('   ');
    expect(component['messageControl'].invalid).toBe(true);

    component['messageControl'].setValue('x'.repeat(1001));
    expect(component['messageControl'].invalid).toBe(true);
  });

  it('givenInvalidForm_whenSubmitting_thenDoesNotSendSchedulingRequest', () => {
    component['submit']();

    expect(component['form'].invalid).toBe(true);
    expect(component['form'].touched).toBe(true);
    expect(schedulingService.startAuditScheduling).not.toHaveBeenCalled();
    expect(dialogRef.close).not.toHaveBeenCalled();
  });

  it('sends only date-range fields when starting date-range scheduling', () => {
    const today: Date = startOfToday();
    component['rangeStartControl'].setValue(today);
    component['rangeEndControl'].setValue(addCalendarDays(today, 13));
    component['durationControl'].setValue('1.5');
    component['messageControl'].setValue('Please propose three dates.');

    component['submit']();

    const expectedRequest: StartAuditSchedulingRequestDto = {
      mode: SchedulingMode.DateRange,
      requestedRangeStartOn: formatLocalDate(today),
      requestedRangeEndOn: formatLocalDate(addCalendarDays(today, 13)),
      messageToBp: 'Please propose three dates.',
      auditDurationInDays: 1.5
    };
    expect(schedulingService.startAuditScheduling).toHaveBeenCalledWith(auditCaseId, expectedRequest);
    expect(store.reload).toHaveBeenCalledTimes(1);
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('sends only the binding date when starting binding-request scheduling', () => {
    const requestedDate: Date = startOfToday();
    component['modeControl'].setValue(SchedulingMode.BindingRequest);
    component['bindingDateControl'].setValue(requestedDate);
    component['messageControl'].setValue('Please confirm the requested date.');
    fixture.detectChanges();

    component['submit']();

    const expectedRequest: StartAuditSchedulingRequestDto = {
      mode: SchedulingMode.BindingRequest,
      requestedDate: formatLocalDate(requestedDate),
      messageToBp: 'Please confirm the requested date.',
      auditDurationInDays: 1
    };
    expect(schedulingService.startAuditScheduling).toHaveBeenCalledWith(auditCaseId, expectedRequest);
    expect(dialogRef.close).toHaveBeenCalledWith(true);
    expect(
      fixture.nativeElement.querySelector('qd-dropdown[data-test-id="start-audit-scheduling-duration"]')
    ).toBeNull();
    expect(
      fixture.nativeElement.querySelector('qd-input[data-test-id="start-audit-scheduling-duration-input"]')
    ).toBeTruthy();
    expect(fixture.nativeElement.querySelector('[data-test-id="start-audit-scheduling-info-banner"]')).toBeNull();
    expect(
      fixture.nativeElement.querySelector('[data-test-id="start-audit-scheduling-calculated-end-date"]')
    ).toBeNull();
  });

  it.each([0.5, 1, 2.5, 5])('accepts a valid numeric binding-request duration of %s days', (duration: number) => {
    component['modeControl'].setValue(SchedulingMode.BindingRequest);
    component['bindingDateControl'].setValue(addCalendarDays(startOfToday(), 1));
    component['durationControl'].setValue(duration);
    component['messageControl'].setValue('Please confirm the requested date.');

    expect(component['durationControl'].valid).toBe(true);
    expect(component['form'].valid).toBe(true);
  });

  it.each([0, 0.4, 0.6, 5.5])('rejects an invalid numeric binding-request duration of %s days', (duration: number) => {
    component['modeControl'].setValue(SchedulingMode.BindingRequest);
    component['bindingDateControl'].setValue(addCalendarDays(startOfToday(), 1));
    component['durationControl'].setValue(duration);
    component['messageControl'].setValue('Please confirm the requested date.');
    fixture.detectChanges();

    expect(component['durationControl'].invalid).toBe(true);
    expect(component['form'].invalid).toBe(true);
    expect(fixture.nativeElement.querySelector('[data-test-id="start-audit-scheduling-submit"]').disabled).toBe(true);
  });

  it('preserves the duration when switching modes', () => {
    component['modeControl'].setValue(SchedulingMode.BindingRequest);
    component['bindingDateControl'].setValue(addCalendarDays(startOfToday(), 1));
    component['durationControl'].setValue(2.5);

    component['modeControl'].setValue(SchedulingMode.DateRange);
    fixture.detectChanges();

    expect(component['durationControl'].value).toBe('2.5');
    expect(
      fixture.nativeElement.querySelector('qd-dropdown[data-test-id="start-audit-scheduling-duration"]')
    ).toBeTruthy();
    expect(
      fixture.nativeElement.querySelector('qd-input[data-test-id="start-audit-scheduling-duration-input"]')
    ).toBeNull();
    expect(fixture.nativeElement.querySelector('[data-test-id="start-audit-scheduling-info-banner"]')).toBeTruthy();
  });

  it('prefills scheduling values and displays the previous confirmed appointment end date', () => {
    const today: Date = startOfToday();
    const previousAuditOn: Date = addCalendarDays(today, 4);
    const requestedRangeStartOn: Date = addCalendarDays(today, 10);
    const requestedRangeEndOn: Date = addCalendarDays(today, 25);
    store.detail.set({
      ...createDetail(),
      auditOn: formatLocalDate(previousAuditOn),
      auditDuration: 2.5,
      scheduling: {
        mode: SchedulingMode.DateRange,
        status: SchedulingStatus.AwaitingBpResponse,
        requestedRangeStartOn: formatLocalDate(requestedRangeStartOn),
        requestedRangeEndOn: formatLocalDate(requestedRangeEndOn),
        messageToBp: 'Please propose three dates.'
      }
    });
    fixture.destroy();
    renderDialog();

    expect(component['isRescheduling']).toBe(true);
    expect(component['rangeStartControl'].value).toEqual(requestedRangeStartOn);
    expect(component['rangeEndControl'].value).toEqual(requestedRangeEndOn);
    expect(component['messageControl'].value).toBe('Please propose three dates.');
    expect(component['previousConfirmedAuditUntil']).toEqual(addCalendarDays(previousAuditOn, 2));
    expect(
      fixture.nativeElement.querySelector('[data-test-id="start-audit-scheduling-previous-appointment"]')
    ).toBeTruthy();
  });

  it('shows the previous appointment but no calculated end date for a new binding request', () => {
    const today: Date = startOfToday();
    const previousAuditOn: Date = addCalendarDays(today, 4);
    const requestedDate: Date = addCalendarDays(today, 10);
    store.detail.set({
      ...createDetail(),
      auditOn: formatLocalDate(previousAuditOn),
      auditDuration: 1.5,
      scheduling: {
        mode: SchedulingMode.BindingRequest,
        status: SchedulingStatus.AwaitingBpResponse,
        requestedAuditOn: formatLocalDate(requestedDate),
        messageToBp: 'Please confirm the requested date.'
      }
    });
    fixture.destroy();
    renderDialog();

    expect(component['previousConfirmedAuditUntil']).toEqual(addCalendarDays(previousAuditOn, 1));
    expect(
      fixture.nativeElement.querySelector('[data-test-id="start-audit-scheduling-previous-appointment"]')
    ).toBeTruthy();
    expect(
      fixture.nativeElement.querySelector('[data-test-id="start-audit-scheduling-calculated-end-date"]')
    ).toBeNull();
  });

  it('keeps the dialog open when the request fails', () => {
    schedulingService.startAuditScheduling.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 409 })));
    component['rangeStartControl'].setValue(startOfToday());
    component['rangeEndControl'].setValue(addCalendarDays(startOfToday(), 13));
    component['messageControl'].setValue('Please propose three dates.');
    fixture.detectChanges();

    component['submit']();
    fixture.detectChanges();

    expect(dialogRef.close).not.toHaveBeenCalled();
    expect(schedulingStore.pending()).toBe(false);
    expect(schedulingStore.error()?.status).toBe(409);
    expect(fixture.nativeElement.querySelector('[data-test-id="start-audit-scheduling-error"]')).toBeTruthy();
  });

  it('givenFailedRequest_whenReopeningDialog_thenStartsWithFreshSchedulingState', () => {
    schedulingService.startAuditScheduling.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 409 })));
    component['rangeStartControl'].setValue(startOfToday());
    component['rangeEndControl'].setValue(addCalendarDays(startOfToday(), 13));
    component['messageControl'].setValue('Please propose three dates.');
    component['submit']();
    expect(schedulingStore.error()?.status).toBe(409);

    fixture.destroy();
    store.detail.set({ ...createDetail(), auditDuration: 2.5 });
    renderDialog();

    expect(schedulingStore.error()).toBeNull();
    expect(schedulingStore.pending()).toBe(false);
    expect(component['durationControl'].value).toBe('2.5');
  });

  it('prevents submission while another request is pending', () => {
    const response = new Subject<void>();
    schedulingService.startAuditScheduling.mockReturnValue(response);
    component['rangeStartControl'].setValue(startOfToday());
    component['rangeEndControl'].setValue(addCalendarDays(startOfToday(), 13));
    component['messageControl'].setValue('Please propose three dates.');

    component['submit']();
    expect(schedulingStore.pending()).toBe(true);
    component['submit']();

    expect(schedulingService.startAuditScheduling).toHaveBeenCalledTimes(1);
    expect(dialogRef.close).not.toHaveBeenCalled();
    response.complete();
  });

  it('cancels without sending a scheduling request', () => {
    component['cancel']();

    expect(schedulingService.startAuditScheduling).not.toHaveBeenCalled();
    expect(dialogRef.close).toHaveBeenCalledWith(false);
  });

  it('uses the start label on the submit button when scheduling for the first time', () => {
    expect(
      fixture.nativeElement.querySelector('[data-test-id="start-audit-scheduling-submit"]').textContent.trim()
    ).toBe('i18n.detail.startScheduling.submit');
  });

  it('uses the submit label on the submit button when changing an existing appointment', () => {
    store.detail.set({
      ...createDetail(),
      auditOn: formatLocalDate(addCalendarDays(startOfToday(), 4)),
      scheduling: {
        mode: SchedulingMode.DateRange,
        status: SchedulingStatus.AwaitingBpResponse,
        requestedRangeStartOn: formatLocalDate(addCalendarDays(startOfToday(), 10)),
        requestedRangeEndOn: formatLocalDate(addCalendarDays(startOfToday(), 25)),
        messageToBp: 'Please propose three dates.'
      }
    });
    fixture.destroy();
    renderDialog();

    expect(
      fixture.nativeElement.querySelector('[data-test-id="start-audit-scheduling-submit"]').textContent.trim()
    ).toBe('i18n.detail.startScheduling.submitChange');
  });

  it('labels the duration in days for date ranges and as duration for binding requests', () => {
    expect(
      fixture.nativeElement.querySelector('qd-dropdown[data-test-id="start-audit-scheduling-duration"]')
    ).toBeTruthy();
    expect(component['durationConfig'].label).toEqual({ i18n: 'i18n.detail.startScheduling.durationDateRange' });

    component['modeControl'].setValue(SchedulingMode.BindingRequest);
    fixture.detectChanges();

    expect(component['durationInputConfig'].label).toEqual({
      i18n: 'i18n.detail.startScheduling.durationBindingRequest'
    });
  });
});

function startOfToday(): Date {
  const today: Date = new Date();
  return new Date(today.getFullYear(), today.getMonth(), today.getDate());
}

function addCalendarDays(date: Date, days: number): Date {
  const result: Date = new Date(date.getFullYear(), date.getMonth(), date.getDate());
  result.setDate(result.getDate() + days);
  return result;
}

function formatLocalDate(date: Date): string {
  const year: number = date.getFullYear();
  const month: string = String(date.getMonth() + 1).padStart(2, '0');
  const day: string = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}
