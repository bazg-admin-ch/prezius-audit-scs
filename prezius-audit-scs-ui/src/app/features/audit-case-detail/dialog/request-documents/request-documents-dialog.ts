import { Component, computed, inject, signal, Signal, WritableSignal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { DialogRef } from '@angular/cdk/dialog';
import { ReactiveFormsModule } from '@angular/forms';
import {
  QdButtonModule,
  QdDialogModule,
  QdFormControl,
  QdFormGroup,
  QdFormModule,
  QdRichtextConfig,
  QdSpinnerModule,
  QD_TABLE_DATA_RESOLVER_TOKEN,
  QdTableConfig,
  QdTableData,
  QdTableDataResolver,
  QdTableDataResolverProps,
  QdTableResolvedData,
  QdTableModule,
  QdTableSelectedRow,
  QdTableSelectedRows,
  QdTextSectionModule
} from '@quadrel-enterprise-ui/framework';
import { TranslateModule } from '@ngx-translate/core';
import { map, Observable, of } from 'rxjs';
import { RequestDocumentsRequestDto } from '../../../../modules/openapi';
import { richtextMaxLength, richtextRequired } from '../../../../shared/utils/richtext-validators';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { RequestDocumentsStore } from './request-documents.store';

type FileColumn = 'fileName';

const REMARK_MAX_LENGTH: number = 1000;

/**
 * qd-table only paginates through a resolver (static [data] is not rendered when pagination is configured),
 * so the uploaded file names are paged client-side here.
 */
class UploadedFilesTableResolver implements QdTableDataResolver<FileColumn> {
  constructor(private readonly rows: QdTableData<FileColumn>) {}

  resolve(props: QdTableDataResolverProps<FileColumn>): Observable<QdTableResolvedData<FileColumn>> {
    const page: number = props.page ?? 0;
    const size: number = props.size ?? (this.rows.length || 1);
    return of({
      data: this.rows.slice(page * size, (page + 1) * size),
      page,
      size,
      totalElements: this.rows.length
    });
  }
}

const toTableRows = (fileNames: string[] | undefined): QdTableData<FileColumn> =>
  (fileNames ?? []).map((fileName: string) => ({ uid: fileName, fileName }));

@Component({
  selector: 'app-request-documents-dialog',
  templateUrl: './request-documents-dialog.html',
  standalone: true,
  providers: [
    RequestDocumentsStore,
    {
      provide: QD_TABLE_DATA_RESOLVER_TOKEN,
      useFactory: (): QdTableDataResolver<FileColumn> =>
        new UploadedFilesTableResolver(
          toTableRows(inject(AuditCaseDetailStore).detail()?.documentReview?.uploadedFileNames)
        )
    }
  ],
  imports: [
    QdButtonModule,
    QdDialogModule,
    QdFormModule,
    QdSpinnerModule,
    QdTableModule,
    QdTextSectionModule,
    ReactiveFormsModule,
    TranslateModule
  ]
})
export class RequestDocumentsDialog {
  private readonly dialogRef = inject(DialogRef<boolean>);
  protected readonly requestStore = inject(RequestDocumentsStore);

  protected readonly selectedFileNames: WritableSignal<string[]> = signal([]);

  protected readonly tableConfig: QdTableConfig<FileColumn> = {
    uid: 'request-documents-files',
    columns: [{ column: 'fileName', type: 'text' }],
    i18ns: 'i18n.detail.requestDocuments.table',
    pagination: { pageSizeDefault: 5, pageSizes: [5, 10, 25] },
    selection: {
      type: 'multiSelect',
      handler: (rows: QdTableSelectedRows<FileColumn>): void =>
        this.selectedFileNames.set(rows.map((row: QdTableSelectedRow<FileColumn>): string => String(row['fileName'])))
    },
    trackRowBy: row => String(row.uid ?? ''),
    whichColumnFillsWidth: 'main',
    mainColumn: 'fileName'
  };

  protected readonly remarkConfig: QdRichtextConfig = {
    label: { i18n: 'i18n.detail.requestDocuments.message' },
    hint: { i18n: 'i18n.detail.requestDocuments.messageHint' }
  };
  protected readonly remarkControl = new QdFormControl<string>('', [
    richtextRequired,
    richtextMaxLength(REMARK_MAX_LENGTH)
  ]);
  protected readonly form = new QdFormGroup({
    remark: this.remarkControl
  });

  private readonly remarkValid: Signal<boolean> = toSignal(
    this.remarkControl.statusChanges.pipe(map((): boolean => this.remarkControl.valid)),
    { initialValue: this.remarkControl.valid }
  );
  protected readonly canSubmit: Signal<boolean> = computed(
    (): boolean => !this.requestStore.pending() && this.selectedFileNames().length > 0 && this.remarkValid()
  );

  protected cancel(): void {
    if (!this.requestStore.pending()) {
      this.dialogRef.close(false);
    }
  }

  protected submit(): void {
    if (!this.canSubmit() || this.form.invalid) {
      return;
    }
    const request: RequestDocumentsRequestDto = {
      flaggedFileNames: this.selectedFileNames(),
      remark: this.remarkControl.value
    };
    this.requestStore.requestDocuments(request).subscribe((): void => this.dialogRef.close(true));
  }
}
