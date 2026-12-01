import { DialogRef } from '@angular/cdk/dialog';
import { HttpErrorResponse } from '@angular/common/http';
import { NO_ERRORS_SCHEMA, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ReactiveFormsModule } from '@angular/forms';
import { QdFormModule } from '@quadrel-enterprise-ui/framework';
import { TranslateModule } from '@ngx-translate/core';
import { of } from 'rxjs';
import {
  AuditCaseDetailDto,
  AuditOrigin,
  AuditStatus,
  LegalBasis,
  UpdateAuditDateRequest
} from '../../../../modules/openapi';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { UpdateAuditDateDialog } from './update-audit-date-dialog';

describe(UpdateAuditDateDialog.name, () => {
  let component: UpdateAuditDateDialog;
  let fixture: ComponentFixture<UpdateAuditDateDialog>;
  let dialogRef: { close: jest.Mock };
  let store: {
    detail: ReturnType<typeof signal<AuditCaseDetailDto | null>>;
    auditDateUpdatePending: ReturnType<typeof signal<boolean>>;
    auditDateUpdateError: ReturnType<typeof signal<HttpErrorResponse | null>>;
    updateAuditDate: jest.Mock;
  };

  const detail: AuditCaseDetailDto = {
    id: '11111111-1111-4111-8111-111111111111',
    status: AuditStatus.AuditOngoing,
    businessId: '270217-PMAC-00-123456',
    businessPartner: {
      id: 'bp-1',
      name: 'Goldschmelze AG'
    },
    legalBasis: LegalBasis.Emkg,
    auditOrigin: AuditOrigin.Manual,
    auditOn: '2026-09-15',
    auditDuration: 2.5
  };

  beforeEach(async () => {
    dialogRef = {
      close: jest.fn()
    };
    store = {
      detail: signal<AuditCaseDetailDto | null>(detail),
      auditDateUpdatePending: signal(false),
      auditDateUpdateError: signal<HttpErrorResponse | null>(null),
      updateAuditDate: jest.fn().mockReturnValue(of(undefined))
    };

    await TestBed.configureTestingModule({
      imports: [UpdateAuditDateDialog, TranslateModule.forRoot()],
      providers: [
        { provide: AuditCaseDetailStore, useValue: store },
        { provide: DialogRef, useValue: dialogRef }
      ]
    })
      .overrideComponent(UpdateAuditDateDialog, {
        set: {
          imports: [QdFormModule, ReactiveFormsModule, TranslateModule],
          schemas: [NO_ERRORS_SCHEMA]
        }
      })
      .compileComponents();

    fixture = TestBed.createComponent(UpdateAuditDateDialog);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('given the dialog when rendered then configures duration, start date and readonly end date in order', () => {
    const fields: (string | null)[] = Array.from(
      fixture.nativeElement.querySelectorAll('qd-dropdown, qd-datepicker'),
      (field: Element) => field.getAttribute('data-test-id')
    );

    expect(fields).toEqual(['update-audit-date-duration', 'update-audit-date-start', 'update-audit-date-end']);
    expect(component['durationControl'].value).toBe('2.5');
    expect(component['startDateControl'].value).toEqual(new Date(2026, 8, 15));
    expect(component['endDateConfig'].readonly).toBe(true);
  });

  it('given the dialog when rendered then displays a blue information banner', () => {
    expect(fixture.nativeElement.querySelector('[data-test-id="update-audit-date-info-banner"]')).toBeTruthy();
    expect(component['infoBannerConfig']).toEqual({
      state: 'info',
      i18n: 'i18n.detail.updateAuditDate.notice'
    });
  });

  it('given the duration dropdown when configured then offers half-day steps from 0.5 through 5.0', () => {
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
  });

  it('given the start date field when selecting a date then allows today and rejects past dates', () => {
    const minimumDate: Date | undefined = component['startDateConfig'].disabledDates?.[0].to;
    expect(minimumDate).toEqual(new Date(new Date().getFullYear(), new Date().getMonth(), new Date().getDate()));

    const yesterday: Date = new Date(minimumDate as Date);
    yesterday.setDate(yesterday.getDate() - 1);
    component['startDateControl'].setValue(yesterday);

    expect(component['startDateControl'].invalid).toBe(true);
  });

  it.each([
    ['0.5', new Date(2026, 8, 15)],
    ['1.0', new Date(2026, 8, 15)],
    ['1.5', new Date(2026, 8, 16)],
    ['2.0', new Date(2026, 8, 16)]
  ])(
    'given duration %s when calculating the end date then uses inclusive calendar days',
    (duration: string, expectedEndDate: Date) => {
      component['startDateControl'].setValue(new Date(2026, 8, 15));
      component['durationControl'].setValue(duration);

      expect(component['endDateControl'].value).toEqual(expectedEndDate);
    }
  );

  it('given valid changes when submitting then updates directly and closes after success', () => {
    const startDate: Date = new Date();
    startDate.setDate(startDate.getDate() + 1);
    component['startDateControl'].setValue(startDate);
    component['durationControl'].setValue('1.5');

    component['submit']();

    const expectedRequest: UpdateAuditDateRequest = {
      auditOn: `${startDate.getFullYear()}-${String(startDate.getMonth() + 1).padStart(2, '0')}-${String(startDate.getDate()).padStart(2, '0')}`,
      auditDurationInDays: 1.5
    };
    expect(store.updateAuditDate).toHaveBeenCalledWith(expectedRequest);
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('given the dialog when cancelling then closes without updating the audit date', () => {
    component['cancel']();

    expect(store.updateAuditDate).not.toHaveBeenCalled();
    expect(dialogRef.close).toHaveBeenCalledWith(false);
  });

  it('given an update error when submitting then shows the error and keeps the dialog open', () => {
    store.updateAuditDate.mockReturnValue(of());
    store.auditDateUpdateError.set(new HttpErrorResponse({ status: 409 }));
    fixture.detectChanges();

    component['submit']();

    expect(fixture.nativeElement.querySelector('[data-test-id="update-audit-date-error"]')).toBeTruthy();
    expect(dialogRef.close).not.toHaveBeenCalled();
  });
});
