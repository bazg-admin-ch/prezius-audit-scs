import { DialogRef } from '@angular/cdk/dialog';
import { HttpErrorResponse } from '@angular/common/http';
import { signal, WritableSignal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import {
  QD_TABLE_DATA_RESOLVER_TOKEN,
  QdDialogSize,
  QdTableDataResolver,
  QdTableSelectedRows
} from '@quadrel-enterprise-ui/framework';
import { StoreModule } from '@ngrx/store';
import { TranslateModule } from '@ngx-translate/core';
import { EMPTY, firstValueFrom, Observable, of } from 'rxjs';
import { RequestDocumentsRequestDto } from '../../../../modules/openapi';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { RequestDocumentsDialog } from './request-documents-dialog';
import { RequestDocumentsStore } from './request-documents.store';

interface RequestStoreMock {
  pending: WritableSignal<boolean>;
  error: WritableSignal<HttpErrorResponse | null>;
  requestDocuments: jest.Mock<Observable<void>, [RequestDocumentsRequestDto]>;
}

describe(RequestDocumentsDialog.name, () => {
  let component: RequestDocumentsDialog;
  let fixture: ComponentFixture<RequestDocumentsDialog>;
  let dialogRef: {
    close: jest.Mock;
    config: { dialogSize: QdDialogSize; title: { i18n: string } };
    keydownEvents: Observable<KeyboardEvent>;
  };
  let requestStore: RequestStoreMock;

  const selectFiles = (fileNames: string[]): void => {
    const rows: QdTableSelectedRows<'fileName'> = fileNames.map((fileName: string, index: number) => ({
      index,
      uid: fileName,
      fileName
    }));
    component['tableConfig'].selection?.handler?.(rows);
    fixture.detectChanges();
  };

  const submitButton = (): HTMLButtonElement =>
    fixture.nativeElement.querySelector('[data-test-id="request-documents-submit"]') as HTMLButtonElement;

  beforeEach(async () => {
    dialogRef = {
      close: jest.fn(),
      config: { dialogSize: QdDialogSize.Default, title: { i18n: 'i18n.detail.requestDocuments.title' } },
      keydownEvents: of()
    };
    requestStore = {
      pending: signal(false),
      error: signal<HttpErrorResponse | null>(null),
      requestDocuments: jest.fn().mockReturnValue(of(undefined))
    };
    const detailStore: { detail: WritableSignal<unknown> } = {
      detail: signal({ documentReview: { uploadedFileNames: ['a.pdf', 'b.pdf', 'c.pdf'] } })
    };

    await TestBed.configureTestingModule({
      imports: [RequestDocumentsDialog, StoreModule.forRoot({}), TranslateModule.forRoot()],
      providers: [
        { provide: DialogRef, useValue: dialogRef },
        { provide: AuditCaseDetailStore, useValue: detailStore }
      ]
    })
      .overrideComponent(RequestDocumentsDialog, {
        remove: { providers: [RequestDocumentsStore] },
        add: { providers: [{ provide: RequestDocumentsStore, useValue: requestStore }] }
      })
      .compileComponents();

    fixture = TestBed.createComponent(RequestDocumentsDialog);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should list the uploaded file names in the table', async () => {
    const resolver: QdTableDataResolver<'fileName'> = fixture.debugElement.injector.get(
      QD_TABLE_DATA_RESOLVER_TOKEN
    ) as unknown as QdTableDataResolver<'fileName'>;
    const first = await firstValueFrom(resolver.resolve({ page: 0, size: 2 }));
    const second = await firstValueFrom(resolver.resolve({ page: 1, size: 2 }));
    expect(first.data.map(row => row['fileName'])).toEqual(['a.pdf', 'b.pdf']);
    expect(second.data.map(row => row['fileName'])).toEqual(['c.pdf']);
    expect(first.totalElements).toBe(3);
    expect(component['tableConfig'].selection?.type).toBe('multiSelect');
    expect(component['tableConfig'].pagination).toBeTruthy();
  });

  it('should keep submit disabled without a selection and remark', () => {
    expect(submitButton().disabled).toBe(true);

    component['submit']();

    expect(requestStore.requestDocuments).not.toHaveBeenCalled();
    expect(dialogRef.close).not.toHaveBeenCalled();
  });

  it('should keep submit disabled when files are selected but the remark is blank', () => {
    selectFiles(['a.pdf']);
    component['remarkControl'].setValue('<p> </p>');
    fixture.detectChanges();

    expect(submitButton().disabled).toBe(true);
    component['submit']();
    expect(requestStore.requestDocuments).not.toHaveBeenCalled();
  });

  it('should keep submit disabled when a remark is given but no file is selected', () => {
    component['remarkControl'].setValue('<p>Please resend</p>');
    fixture.detectChanges();

    expect(submitButton().disabled).toBe(true);
  });

  it('should enable submit with at least one file and a remark', () => {
    selectFiles(['a.pdf']);
    component['remarkControl'].setValue('<p>Please resend</p>');
    fixture.detectChanges();

    expect(submitButton().disabled).toBe(false);
  });

  it('should disable submit again when the selection is cleared', () => {
    selectFiles(['a.pdf']);
    component['remarkControl'].setValue('Please resend');
    selectFiles([]);

    expect(submitButton().disabled).toBe(true);
  });

  it('should keep submit disabled when the remark exceeds 1000 characters', () => {
    selectFiles(['a.pdf']);
    component['remarkControl'].setValue('x'.repeat(1001));
    fixture.detectChanges();

    component['submit']();

    expect(requestStore.requestDocuments).not.toHaveBeenCalled();
  });

  it('should request the selected files with the remark and close with true', () => {
    selectFiles(['a.pdf', 'c.pdf']);
    component['remarkControl'].setValue('<p>Please resend</p>');
    fixture.detectChanges();

    component['submit']();

    expect(requestStore.requestDocuments).toHaveBeenCalledWith({
      flaggedFileNames: ['a.pdf', 'c.pdf'],
      remark: '<p>Please resend</p>'
    });
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('should keep the dialog open and preserve input when the request fails', () => {
    requestStore.requestDocuments.mockReturnValue(EMPTY);
    selectFiles(['a.pdf']);
    component['remarkControl'].setValue('<p>Please resend</p>');
    fixture.detectChanges();

    component['submit']();
    requestStore.error.set(new HttpErrorResponse({ status: 500 }));
    fixture.detectChanges();

    expect(dialogRef.close).not.toHaveBeenCalled();
    expect(fixture.nativeElement.querySelector('p[data-test-id="request-documents-error"]')).toBeTruthy();
    expect(component['remarkControl'].value).toBe('<p>Please resend</p>');
    expect(component['selectedFileNames']()).toEqual(['a.pdf']);
    expect(submitButton().disabled).toBe(false);
  });

  it('should not render an error without a failed request', () => {
    expect(fixture.nativeElement.querySelector('[data-test-id="request-documents-error"]')).toBeNull();
  });

  it('should close with false when cancelling', () => {
    component['cancel']();

    expect(requestStore.requestDocuments).not.toHaveBeenCalled();
    expect(dialogRef.close).toHaveBeenCalledWith(false);
  });

  it('should not close on cancel and disable submit while a request is pending', () => {
    selectFiles(['a.pdf']);
    component['remarkControl'].setValue('Please resend');
    requestStore.pending.set(true);
    fixture.detectChanges();

    component['cancel']();

    expect(dialogRef.close).not.toHaveBeenCalled();
    expect(submitButton().disabled).toBe(true);
    expect(fixture.nativeElement.querySelector('[data-test-id="request-documents-loading"]')).toBeTruthy();
  });
});
