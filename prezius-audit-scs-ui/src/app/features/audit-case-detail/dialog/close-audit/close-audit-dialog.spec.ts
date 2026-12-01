import { HttpErrorResponse } from '@angular/common/http';
import { DIALOG_DATA, DialogRef } from '@angular/cdk/dialog';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { Subject, of, throwError } from 'rxjs';
import de from '../../../../../assets/i18n/de.json';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { CloseAuditDialog } from './close-audit-dialog';

describe(CloseAuditDialog.name, () => {
  let fixture: ComponentFixture<CloseAuditDialog>;
  let dialogRef: {
    close: jest.Mock;
    config: { title: { i18n: string } };
    keydownEvents: ReturnType<typeof of>;
  };
  let detailStore: { closeAudit: jest.Mock };

  const getConfirmButton = (): HTMLButtonElement =>
    fixture.nativeElement.querySelector('[data-test-id="close-audit-confirm"]') as HTMLButtonElement;

  beforeEach(async () => {
    dialogRef = {
      close: jest.fn(),
      config: {
        title: { i18n: 'i18n.detail.closeAudit.title' }
      },
      keydownEvents: of()
    };
    detailStore = { closeAudit: jest.fn().mockReturnValue(of(undefined)) };

    await TestBed.configureTestingModule({
      imports: [CloseAuditDialog, TranslateModule.forRoot()],
      providers: [
        { provide: DialogRef, useValue: dialogRef },
        { provide: DIALOG_DATA, useValue: { auditCaseId: '11111111-1111-4111-8111-111111111111' } },
        { provide: AuditCaseDetailStore, useValue: detailStore }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(CloseAuditDialog);
    fixture.detectChanges();
    const translations: TranslateService = TestBed.inject(TranslateService);
    translations.setTranslation('de', de);
    translations.use('de');
    fixture.detectChanges();
  });

  afterEach(() => {
    fixture.destroy();
  });

  it('givenCloseDialog_whenRendering_thenShowsFeatureCopyWithoutDocumentCheckbox', (): void => {
    const element: HTMLElement = fixture.nativeElement;

    expect(dialogRef.config.title.i18n).toBe('i18n.detail.closeAudit.title');
    expect(element.querySelector('[data-test-id="close-audit-notice"]')?.textContent?.trim()).toBe(
      'Hinweis: Dieser Vorgang ist unwiderruflich.'
    );
    expect(element.querySelector('qd-text-section-headline')?.textContent?.trim()).toBe('Audit abschliessen?');
    expect(element.querySelector('[data-test-id="close-audit-cancel"]')?.textContent?.trim()).toBe('Abbrechen');
    expect(element.querySelector('[data-test-id="close-audit-confirm"]')?.textContent?.trim()).toBe('Bestätigen');
    expect(element.querySelector('qd-checkboxes')).toBeNull();
    expect(detailStore.closeAudit).not.toHaveBeenCalled();
  });

  it('givenCancel_whenClickingCancel_thenClosesWithoutClosingTheAudit', (): void => {
    fixture.nativeElement.querySelector('[data-test-id="close-audit-cancel"]')?.click();

    expect(dialogRef.close).toHaveBeenCalledWith(false);
    expect(detailStore.closeAudit).not.toHaveBeenCalled();
  });

  it('givenConfirmation_whenSubmitting_thenClosesAfterSuccess', (): void => {
    getConfirmButton().click();

    expect(detailStore.closeAudit).toHaveBeenCalledTimes(1);
    expect(detailStore.closeAudit).toHaveBeenCalledWith('11111111-1111-4111-8111-111111111111');
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('givenRequestPending_whenConfirmingAgain_thenSendsOnlyOneRequest', (): void => {
    const response: Subject<void> = new Subject<void>();
    detailStore.closeAudit.mockReturnValue(response);
    const confirmButton: HTMLButtonElement = getConfirmButton();

    confirmButton.click();
    confirmButton.click();
    fixture.detectChanges();

    expect(detailStore.closeAudit).toHaveBeenCalledTimes(1);
    expect(confirmButton.disabled).toBe(true);

    response.next();
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('givenRequestFailure_whenConfirming_thenKeepsDialogOpenAndShowsRetryableError', (): void => {
    detailStore.closeAudit.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 409 })));
    getConfirmButton().click();
    fixture.detectChanges();

    expect(dialogRef.close).not.toHaveBeenCalled();
    expect(fixture.nativeElement.querySelector('[data-test-id="close-audit-error"]')?.textContent).toContain('(409)');
    expect(getConfirmButton().disabled).toBe(false);
  });
});
