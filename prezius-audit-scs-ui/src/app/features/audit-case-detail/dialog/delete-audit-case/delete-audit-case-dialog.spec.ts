import { DIALOG_DATA, DialogRef } from '@angular/cdk/dialog';
import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { of, Subject, throwError } from 'rxjs';
import de from '../../../../../assets/i18n/de.json';
import { AuditCaseLifecycleService } from '../../../../modules/openapi';
import { DeleteAuditCaseDialog } from './delete-audit-case-dialog';

describe(DeleteAuditCaseDialog.name, () => {
  let fixture: ComponentFixture<DeleteAuditCaseDialog>;
  let dialogRef: { close: jest.Mock; config: { title: { i18n: string } }; keydownEvents: ReturnType<typeof of> };
  let service: { deleteManualAuditCase: jest.Mock };
  const auditCaseId: string = '11111111-1111-4111-8111-111111111111';
  const confirmButton = (): HTMLButtonElement =>
    fixture.nativeElement.querySelector('[data-test-id="delete-audit-confirm"]');

  beforeEach(async (): Promise<void> => {
    dialogRef = {
      close: jest.fn(),
      config: { title: { i18n: 'i18n.deleteAudit.title' } },
      keydownEvents: of()
    };
    service = { deleteManualAuditCase: jest.fn().mockReturnValue(of(undefined)) };
    await TestBed.configureTestingModule({
      imports: [DeleteAuditCaseDialog, TranslateModule.forRoot()],
      providers: [
        { provide: DialogRef, useValue: dialogRef },
        { provide: DIALOG_DATA, useValue: { auditCaseId } },
        { provide: AuditCaseLifecycleService, useValue: service }
      ]
    }).compileComponents();
    const translation = TestBed.inject(TranslateService);
    translation.setTranslation('de', de);
    translation.use('de');
    fixture = TestBed.createComponent(DeleteAuditCaseDialog);
    fixture.detectChanges();
  });

  afterEach((): void => fixture.destroy());

  it('givenDeleteDialog_whenRendering_thenShowsExactWarningQuestionAndRedConfirmationWithoutRequest', (): void => {
    const element: HTMLElement = fixture.nativeElement;
    expect(element.textContent).toContain('Geplantes Audit löschen');
    expect(element.querySelector('[data-test-id="delete-audit-notice"]')?.textContent?.trim()).toBe(
      'Das vorliegende Audit wird gelöscht. Diese Aktion ist unwiderruflich.'
    );
    expect(element.querySelector('qd-text-section-headline')?.textContent?.trim()).toBe('Audit löschen?');
    expect(element.querySelector('[data-test-id="delete-audit-cancel"]')?.textContent?.trim()).toBe('Abbrechen');
    expect(confirmButton().textContent?.trim()).toBe('Löschen');
    expect(confirmButton().getAttribute('color')).toBe('critical');
    expect(service.deleteManualAuditCase).not.toHaveBeenCalled();
  });

  it('givenCancelSelection_whenCanceling_thenClosesWithoutDeleting', (): void => {
    fixture.nativeElement.querySelector('[data-test-id="delete-audit-cancel"]').click();
    expect(dialogRef.close).toHaveBeenCalledWith(false);
    expect(service.deleteManualAuditCase).not.toHaveBeenCalled();
  });

  it('givenConfirmation_whenDeleting_thenUsesProvidedUuidAndClosesOnlyAfterSuccess', (): void => {
    const response = new Subject<void>();
    service.deleteManualAuditCase.mockReturnValue(response);
    confirmButton().click();
    confirmButton().click();
    fixture.detectChanges();
    expect(service.deleteManualAuditCase).toHaveBeenCalledTimes(1);
    expect(service.deleteManualAuditCase).toHaveBeenCalledWith(auditCaseId);
    expect(confirmButton().disabled).toBe(true);
    expect(dialogRef.close).not.toHaveBeenCalled();
    response.next();
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it.each([403, 404, 409, 503])(
    'givenDeleteFailure_whenConfirming_thenKeepsDialogOpenAndDisplaysRetryableError (%s)',
    (status: number): void => {
      service.deleteManualAuditCase.mockReturnValue(throwError(() => new HttpErrorResponse({ status })));
      confirmButton().click();
      fixture.detectChanges();
      expect(dialogRef.close).not.toHaveBeenCalled();
      expect(
        fixture.nativeElement.querySelector('[data-test-id="delete-audit-error"]')?.textContent?.trim()
      ).toBeTruthy();
      expect(confirmButton().disabled).toBe(false);
      service.deleteManualAuditCase.mockReturnValue(of(undefined));
      confirmButton().click();
      expect(dialogRef.close).toHaveBeenCalledWith(true);
    }
  );
});
