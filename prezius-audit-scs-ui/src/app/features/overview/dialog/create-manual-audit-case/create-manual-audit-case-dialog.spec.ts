import { DialogRef } from '@angular/cdk/dialog';
import { HttpErrorResponse } from '@angular/common/http';
import { NO_ERRORS_SCHEMA } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ReactiveFormsModule } from '@angular/forms';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { QdFormModule } from '@quadrel-enterprise-ui/framework';
import { of, Subject, throwError } from 'rxjs';
import de from '../../../../../assets/i18n/de.json';
import {
  AuditCaseLifecycleService,
  CreateManualAuditCase201Response,
  EligibleBusinessPartnerDto,
  LegalBasis,
  UIInfoService
} from '../../../../modules/openapi';
import { OverviewStore } from '../../overview.store';
import { CreateManualAuditCaseDialog } from './create-manual-audit-case-dialog';

describe(CreateManualAuditCaseDialog.name, () => {
  let fixture: ComponentFixture<CreateManualAuditCaseDialog>;
  let component: CreateManualAuditCaseDialog;
  let close: jest.Mock;
  let createManualAuditCase: jest.Mock;
  let getEligibleBusinessPartners: jest.Mock;
  const bpId: string = '1000131412';
  const confirmButton = (): HTMLButtonElement =>
    fixture.nativeElement.querySelector('[data-test-id="create-audit-confirm"]');
  const selectValues = (basis: LegalBasis = LegalBasis.Emkg): void => {
    component['legalBasisControl'].setValue(basis);
    component['partnerControl'].setValue(bpId);
    fixture.detectChanges();
  };

  beforeEach(async (): Promise<void> => {
    close = jest.fn();
    createManualAuditCase = jest.fn().mockReturnValue(of({ id: 'created-uuid' }));
    getEligibleBusinessPartners = jest.fn().mockReturnValue(of([{ businessPartnerId: bpId, name: 'Gold AG' }]));
    await TestBed.configureTestingModule({
      imports: [CreateManualAuditCaseDialog, TranslateModule.forRoot()],
      providers: [
        OverviewStore,
        { provide: DialogRef, useValue: { close } },
        { provide: UIInfoService, useValue: { getEligibleBusinessPartners } },
        { provide: AuditCaseLifecycleService, useValue: { createManualAuditCase } }
      ]
    })
      .overrideComponent(CreateManualAuditCaseDialog, {
        set: { imports: [QdFormModule, ReactiveFormsModule, TranslateModule], schemas: [NO_ERRORS_SCHEMA] }
      })
      .compileComponents();
    const translation = TestBed.inject(TranslateService);
    translation.setTranslation('de', de);
    translation.use('de');
    fixture = TestBed.createComponent(CreateManualAuditCaseDialog);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach((): void => fixture.destroy());

  it('givenNewDialog_whenOpening_thenLoadsFreshEligiblePartnersAndRequiresBothSelectionsWithoutDefaults', (): void => {
    expect(getEligibleBusinessPartners).toHaveBeenCalledTimes(1);
    expect(component['form'].value).toEqual({ legalBasis: null, businessPartnerId: null });
    expect(component['legalBasisConfig'].options).toEqual([
      { value: 'EMKG', i18n: 'i18n.overview.table.legalBasis.EMKG' },
      { value: 'GWG', i18n: 'i18n.overview.table.legalBasis.GWG' }
    ]);
    expect(component['partnerConfig']()).toMatchObject({ filter: true, options: [{ value: bpId, i18n: 'Gold AG' }] });
    expect(confirmButton().disabled).toBe(true);
    component['confirm']();
    expect(createManualAuditCase).not.toHaveBeenCalled();
    component['legalBasisControl'].setValue(LegalBasis.Emkg);
    fixture.detectChanges();
    expect(confirmButton().disabled).toBe(true);
    expect(fixture.nativeElement.textContent).toContain('Audit anlegen?');
    expect(fixture.nativeElement.textContent).toContain('Abbrechen');
    expect(fixture.nativeElement.textContent).toContain('Anlegen');
  });

  it.each([LegalBasis.Emkg, LegalBasis.Gwg])(
    'givenValidManualAuditInput_whenCreateSucceeds_thenClosesWithReturnedCaseId (%s)',
    (basis: LegalBasis): void => {
      selectValues(basis);
      confirmButton().click();
      expect(createManualAuditCase).toHaveBeenCalledWith({ businessPartnerId: bpId, legalBasis: basis });
      expect(close).toHaveBeenCalledWith('created-uuid');
    }
  );

  it('givenCancelSelection_whenClosingCreateDialog_thenDoesNotCreate', (): void => {
    fixture.nativeElement.querySelector('[data-test-id="create-audit-cancel"]').click();
    expect(close).toHaveBeenCalledWith(false);
    expect(createManualAuditCase).not.toHaveBeenCalled();
  });

  it('givenPendingCreate_whenConfirmingAgain_thenPreventsDuplicateRequestsAndCancel', (): void => {
    const response = new Subject<CreateManualAuditCase201Response>();
    createManualAuditCase.mockReturnValue(response);
    selectValues();
    component['confirm']();
    component['confirm']();
    component['cancel']();
    fixture.detectChanges();
    expect(createManualAuditCase).toHaveBeenCalledTimes(1);
    expect(confirmButton().disabled).toBe(true);
    expect(close).not.toHaveBeenCalled();
    response.next({ id: 'created-uuid' });
    expect(close).toHaveBeenCalledWith('created-uuid');
  });

  it.each([403, 404, 422, 503])(
    'givenCreateFailure_whenSubmitting_thenKeepsDialogOpenAndPreservesSelections (%s)',
    (status: number): void => {
      createManualAuditCase.mockReturnValue(throwError(() => new HttpErrorResponse({ status })));
      selectValues(LegalBasis.Gwg);
      confirmButton().click();
      fixture.detectChanges();
      expect(close).not.toHaveBeenCalled();
      expect(component['form'].value).toEqual({ legalBasis: LegalBasis.Gwg, businessPartnerId: bpId });
      expect(fixture.nativeElement.querySelector('[data-test-id="create-audit-error"]')?.textContent).toContain(
        `(${status})`
      );
      expect(confirmButton().disabled).toBe(false);
    }
  );

  it('givenEligibilityLoadingOrFailed_whenSubmitting_thenPreventsCreateAndAllowsExplicitRetry', (): void => {
    const response = new Subject<EligibleBusinessPartnerDto[]>();
    getEligibleBusinessPartners.mockReturnValue(response);
    component['store'].loadEligiblePartners();
    selectValues();
    component['confirm']();
    expect(createManualAuditCase).not.toHaveBeenCalled();
    response.error(new HttpErrorResponse({ status: 503 }));
    fixture.detectChanges();
    component['confirm']();
    expect(createManualAuditCase).not.toHaveBeenCalled();
    expect(fixture.nativeElement.querySelector('[data-test-id="create-audit-partners-error"]')).toBeTruthy();
    getEligibleBusinessPartners.mockReturnValue(of([]));
    fixture.nativeElement.querySelector('[data-test-id="create-audit-partners-retry"]').click();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[data-test-id="create-audit-partners-error"]')).toBeNull();
    expect(fixture.nativeElement.querySelector('[data-test-id="create-audit-partners-empty"]')).toBeTruthy();
  });

  it('givenDialogReopened_whenOpening_thenReloadsEligibilityInsteadOfUsingCachedChoices', (): void => {
    fixture.destroy();
    fixture = TestBed.createComponent(CreateManualAuditCaseDialog);
    fixture.detectChanges();
    expect(getEligibleBusinessPartners).toHaveBeenCalledTimes(2);
  });

  it('givenSelectedPartnerNoLongerInEligibleChoices_whenReloading_thenPreventsSubmittingStaleSelection', (): void => {
    selectValues();
    getEligibleBusinessPartners.mockReturnValue(of([]));
    component['store'].loadEligiblePartners();
    fixture.detectChanges();
    expect(confirmButton().disabled).toBe(true);
    component['confirm']();
    expect(createManualAuditCase).not.toHaveBeenCalled();
    expect(component['legalBasisControl'].value).toBe(LegalBasis.Emkg);
  });
});
