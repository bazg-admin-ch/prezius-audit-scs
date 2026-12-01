import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { DialogRef } from '@angular/cdk/dialog';
import { TranslateModule } from '@ngx-translate/core';
import {
  QdButtonModule,
  QdDialogModule,
  QdFormCheckboxesConfiguration,
  QdFormModule,
  QdSpinnerModule,
  QdTextSectionModule
} from '@quadrel-enterprise-ui/framework';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';

@Component({
  selector: 'app-start-audit-dialog',
  templateUrl: './start-audit-dialog.html',
  standalone: true,
  imports: [QdButtonModule, QdDialogModule, QdFormModule, QdSpinnerModule, QdTextSectionModule, TranslateModule]
})
export class StartAuditDialog {
  private readonly dialogRef = inject(DialogRef);
  private readonly auditCaseDetailStore = inject(AuditCaseDetailStore);

  protected confirmationValues: string[] = [];
  protected readonly confirmationCheckboxesConfig: QdFormCheckboxesConfiguration = {
    options: [{ i18n: 'i18n.detail.startAudit.checkbox', value: 'confirmed' }]
  };
  protected readonly loading = signal(false);
  protected readonly error = signal<HttpErrorResponse | null>(null);

  protected isConfirmationChecked(): boolean {
    return this.confirmationValues.includes('confirmed');
  }

  protected cancel(): void {
    this.dialogRef.close(false);
  }

  protected startAudit(): void {
    if (!this.isConfirmationChecked() || this.loading()) {
      return;
    }

    this.loading.set(true);
    this.error.set(null);
    this.auditCaseDetailStore.startAudit().subscribe({
      next: () => {
        this.dialogRef.close(true);
      },
      error: (error: unknown) => {
        this.loading.set(false);
        this.error.set(error instanceof HttpErrorResponse ? error : new HttpErrorResponse({ error }));
      }
    });
  }
}
