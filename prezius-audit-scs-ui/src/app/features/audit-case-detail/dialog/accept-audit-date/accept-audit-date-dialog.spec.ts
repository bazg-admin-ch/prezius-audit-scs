import { DialogRef } from '@angular/cdk/dialog';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { NO_ERRORS_SCHEMA, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { StoreModule } from '@ngrx/store';
import { QdPageModule } from '@quadrel-enterprise-ui/framework';
import { of, Subject, throwError } from 'rxjs';
import de from '../../../../../assets/i18n/de.json';
import en from '../../../../../assets/i18n/en.json';
import fr from '../../../../../assets/i18n/fr.json';
import itTranslations from '../../../../../assets/i18n/it.json';
import {
  AuditCaseDetailDto,
  AuditSchedulingService,
  AuditStatus,
  AuditOrigin,
  LegalBasis,
  SchedulingMode,
  SchedulingStatus
} from '../../../../modules/openapi';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { AcceptAuditDateDialog } from './accept-audit-date-dialog';
import { AcceptAuditDateStore } from './accept-audit-date.store';

describe(AcceptAuditDateDialog.name, () => {
  let fixture: ComponentFixture<AcceptAuditDateDialog>;
  let component: AcceptAuditDateDialog;
  let store: InstanceType<typeof AcceptAuditDateStore>;
  let dialogRef: { close: jest.Mock };
  let schedulingService: { acceptAuditDateRequest: jest.Mock };
  let detailStore: {
    auditCaseId: ReturnType<typeof signal<string>>;
    detail: ReturnType<typeof signal<AuditCaseDetailDto | null>>;
    reload: jest.Mock;
  };
  const auditCaseId: string = '11111111-1111-4111-8111-111111111111';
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
      requestedAuditOn: '2026-10-20'
    }
  };

  beforeEach(async () => {
    dialogRef = { close: jest.fn() };
    detailStore = { auditCaseId: signal(auditCaseId), detail: signal(detail), reload: jest.fn() };
    schedulingService = { acceptAuditDateRequest: jest.fn().mockReturnValue(of(undefined)) };
    await TestBed.configureTestingModule({
      imports: [AcceptAuditDateDialog, StoreModule.forRoot({}), TranslateModule.forRoot()],
      providers: [
        { provide: DialogRef, useValue: dialogRef },
        { provide: AuditCaseDetailStore, useValue: detailStore },
        { provide: AuditSchedulingService, useValue: schedulingService }
      ]
    })
      .overrideComponent(AcceptAuditDateDialog, {
        set: { imports: [DatePipe, QdPageModule, TranslateModule], schemas: [NO_ERRORS_SCHEMA] }
      })
      .compileComponents();
    TestBed.inject(TranslateService).setTranslation('de', de);
    TestBed.inject(TranslateService).use('de');
    fixture = TestBed.createComponent(AcceptAuditDateDialog);
    component = fixture.componentInstance;
    store = fixture.debugElement.injector.get(AcceptAuditDateStore);
    fixture.detectChanges();
  });

  afterEach(() => fixture.destroy());

  it.each(Object.entries({ de, fr, it: itTranslations, en }))(
    'given%sLanguage_whenOpeningBindingDialog_thenShowsLocalizedNoticeAndDate',
    (language: string, dictionary: Readonly<Record<string, string>>) => {
      TestBed.inject(TranslateService).setTranslation(language, dictionary);
      TestBed.inject(TranslateService).use(language);
      fixture.detectChanges();
      const banner: HTMLElement = fixture.nativeElement.querySelector('[data-test-id="accept-audit-date-notice"]');
      expect(banner.classList.contains('qd-page-info-banner-info')).toBe(true);
      expect(banner.querySelector('.message > span')?.textContent?.trim()).toBe(
        dictionary['i18n.detail.acceptDate.notice']
      );
      expect(fixture.nativeElement.querySelector('[data-test-id="accept-audit-date-request"]').textContent.trim()).toBe(
        dictionary['i18n.detail.acceptDate.requestedDate'].replace('{{date}}', '20.10.2026')
      );
    }
  );

  it('givenAcceptance_whenServerSucceeds_thenReloadsAndCloses', () => {
    component['accept']();
    expect(schedulingService.acceptAuditDateRequest).toHaveBeenCalledWith(auditCaseId);
    expect(detailStore.reload).toHaveBeenCalledTimes(1);
    expect(dialogRef.close).toHaveBeenCalledWith('accepted');
  });

  it('givenBindingRequest_whenOpeningDialog_thenShowsTheThreeRequiredActions', () => {
    const buttons: HTMLButtonElement[] = Array.from(fixture.nativeElement.querySelectorAll('qd-dialog-action button'));
    expect(buttons.map((button: HTMLButtonElement): string => button.textContent?.trim() ?? '')).toEqual([
      'Abbrechen',
      'Alternativtermin anfragen',
      'Termin bestätigen'
    ]);
    expect(buttons[1].getAttribute('color')).toBe('critical');
    expect(buttons[2].getAttribute('color')).toBe('primary');
  });

  it('givenServerError_whenAccepting_thenKeepsDialogOpenAndAllowsRetry', () => {
    schedulingService.acceptAuditDateRequest.mockReturnValueOnce(
      throwError(() => new HttpErrorResponse({ status: 409 }))
    );
    component['accept']();
    fixture.detectChanges();
    expect(store.error()?.status).toBe(409);
    expect(fixture.nativeElement.querySelector('[data-test-id="accept-audit-date-error"]')).toBeTruthy();
    expect(dialogRef.close).not.toHaveBeenCalled();
    component['accept']();
    expect(dialogRef.close).toHaveBeenCalledWith('accepted');
  });

  it('givenPendingRequest_whenAcceptingAgain_thenPreventsDuplicateSubmissions', () => {
    const response = new Subject<void>();
    schedulingService.acceptAuditDateRequest.mockReturnValue(response);
    component['accept']();
    fixture.detectChanges();
    component['accept']();
    expect(schedulingService.acceptAuditDateRequest).toHaveBeenCalledTimes(1);
    expect(fixture.nativeElement.querySelector('[data-test-id="accept-audit-date-submit"]').disabled).toBe(true);
    response.complete();
  });

  it('givenAlternativeOrCancel_whenClicked_thenClosesWithoutAcceptance', () => {
    component['alternatives']();
    expect(dialogRef.close).toHaveBeenCalledWith('alternatives');
    component['cancel']();
    expect(schedulingService.acceptAuditDateRequest).not.toHaveBeenCalled();
  });
});
