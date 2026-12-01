import { DialogRef } from '@angular/cdk/dialog';
import { HttpErrorResponse } from '@angular/common/http';
import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { QdDialogSize } from '@quadrel-enterprise-ui/framework';
import { StoreModule } from '@ngrx/store';
import { TranslateModule } from '@ngx-translate/core';
import { of } from 'rxjs';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { CancelAuditDialog } from './cancel-audit-dialog';

describe(CancelAuditDialog.name, () => {
  let component: CancelAuditDialog;
  let fixture: ComponentFixture<CancelAuditDialog>;
  let dialogRef: {
    close: jest.Mock;
    config: { dialogSize: QdDialogSize; title: { i18n: string } };
    keydownEvents: ReturnType<typeof of>;
  };
  let store: {
    cancelAuditPending: ReturnType<typeof signal<boolean>>;
    cancelAuditError: ReturnType<typeof signal<HttpErrorResponse | null>>;
    cancelAuditCase: jest.Mock;
  };

  beforeEach(async () => {
    dialogRef = {
      close: jest.fn(),
      config: {
        dialogSize: QdDialogSize.Default,
        title: { i18n: 'i18n.detail.cancelAudit.title' }
      },
      keydownEvents: of()
    };
    store = {
      cancelAuditPending: signal(false),
      cancelAuditError: signal<HttpErrorResponse | null>(null),
      cancelAuditCase: jest.fn().mockReturnValue(of(undefined))
    };

    await TestBed.configureTestingModule({
      imports: [CancelAuditDialog, StoreModule.forRoot({}), TranslateModule.forRoot()],
      providers: [
        { provide: DialogRef, useValue: dialogRef },
        { provide: AuditCaseDetailStore, useValue: store }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(CancelAuditDialog);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('given an empty reason when submitting then keeps confirmation disabled', () => {
    const confirmButton = fixture.nativeElement.querySelector(
      '[data-test-id="cancel-audit-confirm"]'
    ) as HTMLButtonElement;

    expect(confirmButton.disabled).toBe(true);

    component['submit']();

    expect(store.cancelAuditCase).not.toHaveBeenCalled();
    expect(dialogRef.close).not.toHaveBeenCalled();
  });

  it('given a valid reason when submitting then cancels the audit and closes the dialog', () => {
    component['reasonControl'].setValue('Audit no longer required');
    fixture.detectChanges();

    component['submit']();

    expect(store.cancelAuditCase).toHaveBeenCalledWith({
      cancelReason: 'Audit no longer required'
    });
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('given a reason longer than 1000 characters when submitting then keeps confirmation disabled', () => {
    component['reasonControl'].setValue('x'.repeat(1001));
    fixture.detectChanges();

    const confirmButton = fixture.nativeElement.querySelector(
      '[data-test-id="cancel-audit-confirm"]'
    ) as HTMLButtonElement;
    component['submit']();

    expect(confirmButton.disabled).toBe(true);
    expect(store.cancelAuditCase).not.toHaveBeenCalled();
  });

  it('given a cancellation error then keeps the dialog open and renders the error', () => {
    store.cancelAuditError.set(new HttpErrorResponse({ status: 409 }));
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[data-test-id="cancel-audit-error"]')).toBeTruthy();
    expect(dialogRef.close).not.toHaveBeenCalled();
  });

  it('when canceling the dialog then closes without canceling the audit', () => {
    component['cancel']();

    expect(store.cancelAuditCase).not.toHaveBeenCalled();
    expect(dialogRef.close).toHaveBeenCalledWith(false);
  });
});
