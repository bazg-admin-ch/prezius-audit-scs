import { HttpErrorResponse } from '@angular/common/http';
import { DialogRef } from '@angular/cdk/dialog';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { TranslateModule } from '@ngx-translate/core';
import { of, throwError } from 'rxjs';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { StartAuditDialog } from './start-audit-dialog';

describe(StartAuditDialog.name, () => {
  let component: StartAuditDialog;
  let fixture: ComponentFixture<StartAuditDialog>;
  let dialogRef: {
    close: jest.Mock;
    config: { title: { i18n: string } };
    keydownEvents: ReturnType<typeof of>;
  };
  let detailStore: { startAudit: jest.Mock };

  const getConfirmButton = (): HTMLButtonElement =>
    fixture.nativeElement.querySelector('[data-test-id="start-audit-confirm"]') as HTMLButtonElement;

  const selectConfirmation = (): void => {
    fixture.debugElement
      .query(By.css('[data-test-id="start-audit-confirmation"]'))
      .triggerEventHandler('valuesChange', ['confirmed']);
    fixture.detectChanges();
  };

  beforeEach(async () => {
    dialogRef = {
      close: jest.fn(),
      config: {
        title: { i18n: 'i18n.detail.startAudit.title' }
      },
      keydownEvents: of()
    };
    detailStore = { startAudit: jest.fn().mockReturnValue(of(undefined)) };

    await TestBed.configureTestingModule({
      imports: [StartAuditDialog, TranslateModule.forRoot()],
      providers: [
        { provide: DialogRef, useValue: dialogRef },
        { provide: AuditCaseDetailStore, useValue: detailStore }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(StartAuditDialog);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    fixture.destroy();
  });

  it('disables confirmation until the mandatory checkbox is selected', () => {
    const confirmButton = getConfirmButton();

    expect(confirmButton.disabled).toBe(true);
    expect(component['isConfirmationChecked']()).toBe(false);
    expect(detailStore.startAudit).not.toHaveBeenCalled();

    selectConfirmation();

    expect(confirmButton.disabled).toBe(false);
    expect(component['isConfirmationChecked']()).toBe(true);
  });

  it('starts the audit and closes the dialog after confirmation', () => {
    const confirmButton = getConfirmButton();
    selectConfirmation();

    confirmButton.click();

    expect(detailStore.startAudit).toHaveBeenCalledWith();
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('keeps the dialog open and shows an error when starting the audit fails', () => {
    detailStore.startAudit.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 409 })));
    selectConfirmation();

    const confirmButton = getConfirmButton();
    confirmButton.click();
    fixture.detectChanges();

    expect(dialogRef.close).not.toHaveBeenCalled();
    expect(fixture.nativeElement.querySelector('[data-test-id="start-audit-error"]')).toBeTruthy();
  });
});
